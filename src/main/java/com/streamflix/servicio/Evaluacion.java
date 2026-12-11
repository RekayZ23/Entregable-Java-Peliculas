package com.streamflix.servicio;

import com.streamflix.modelo.Interaccion;
import com.streamflix.modelo.Perfil;
import com.streamflix.servicio.ArbolDecision.Ejemplo;

import java.sql.SQLException;
import java.util.*;

/**
 * Validación cruzada de k particiones (k-fold) de todos los modelos del sistema.
 *
 * En cada partición se entrena con (k-1)/k de las interacciones y se prueba con el resto.
 * Los perfiles, el árbol y los recomendadores se reconstruyen SOLO con los datos de entrenamiento.
 */
public class Evaluacion {

    // ------------------------------------------------------------------ nombres de modelos
    public static final String ALEATORIO = "Aleatorio (referencia)";
    public static final String ACTUAL = "Ranking general (sistema actual)";
    public static final String COLAB = "Filtrado colaborativo";
    public static final String CARACT = "Por características";
    public static final String HIBRIDO = "Híbrido (30 % colaborativo)";
    public static final String ARBOL = "Árbol de decisión";

    public static final String BASE = "Línea base (clase mayoritaria)";
    public static final String ARBOL_PROPIO = "Árbol propio";
    public static final String J48 = "J48 (Weka)";

    public static final String M_EXACTITUD = "exactitud", M_PRECISION = "precision", M_SENSIBILIDAD = "sensibilidad", M_F1 = "f1";
    public static final String M_RMSE = "rmse", M_MAE = "mae";
    public static final String M_P10 = "p10", M_R10 = "r10", M_HIT = "hit", M_NDCG = "ndcg",
                               M_CALIF = "calificacion", M_MIN = "minutos";

    // ------------------------------------------------------------------ resultados
    public static class Serie {
        public final double[] v;
        public Serie(int k) { v = new double[k]; Arrays.fill(v, Double.NaN); }
        public double media() {
            double s = 0; int n = 0;
            for (double x : v) if (!Double.isNaN(x)) { s += x; n++; }
            return n == 0 ? Double.NaN : s / n;
        }
        public double desv() {
            double m = media(), s = 0; int n = 0;
            for (double x : v) if (!Double.isNaN(x)) { s += (x - m) * (x - m); n++; }
            return n < 2 ? 0 : Math.sqrt(s / (n - 1));
        }
    }

    public static class Resultado {
        public int folds, interacciones;
        public long milisegundos;
        public String errorWeka;
        private final Map<String, Map<String, Serie>> datos = new LinkedHashMap<>();

        Serie s(String metrica, String modelo) {
            return datos.computeIfAbsent(metrica, x -> new LinkedHashMap<>())
                        .computeIfAbsent(modelo, x -> new Serie(folds));
        }
        public Map<String, Serie> de(String metrica) {
            Map<String, Serie> m = datos.get(metrica);
            return m == null ? new LinkedHashMap<>() : m;
        }
    }

    private interface Recomendador { List<Integer> top(Perfil u); }

    // ------------------------------------------------------------------ caché
    private static List<Interaccion> baseCache;
    private static int foldsCache;
    private static Resultado resultadoCache;

    public static synchronized Resultado obtener(int folds) throws SQLException {
        List<Interaccion> datos = Datos.obtener();
        if (datos != baseCache || folds != foldsCache) {
            resultadoCache = ejecutar(datos, folds, 2026L);
            baseCache = datos;
            foldsCache = folds;
        }
        return resultadoCache;
    }

    // ------------------------------------------------------------------ validación cruzada
    public static Resultado ejecutar(List<Interaccion> datos, int k, long semilla) {
        long t0 = System.currentTimeMillis();
        Resultado r = new Resultado();
        r.folds = k;
        r.interacciones = datos.size();

        List<Interaccion> mezcla = new ArrayList<>(datos);
        Collections.shuffle(mezcla, new Random(semilla));

        for (int f = 0; f < k; f++) {
            List<Interaccion> train = new ArrayList<>(), test = new ArrayList<>();
            for (int i = 0; i < mezcla.size(); i++) (i % k == f ? test : train).add(mezcla.get(i));

            ModeloRecomendador mt = ModeloRecomendador.de(train, 0);
            DatasetArbol ds = new DatasetArbol(train, mt);

            List<Interaccion> testValido = new ArrayList<>();
            for (Interaccion i : test) if (mt.perfiles.containsKey(i.getIdUsuario())) testValido.add(i);

            clasificacion(r, f, mt, ds, testValido);
            prediccionPuntuaciones(r, f, mt, testValido);
            ranking(r, f, mt, ds, testValido, semilla);
        }
        r.milisegundos = System.currentTimeMillis() - t0;
        return r;
    }

    private static double puntuacion(Interaccion i) {
        return i.getCalificacion() != null ? i.getCalificacion() : 1.0;
    }

    // ---- 1. Clasificación: ¿le gustará la película? ----
    private static void clasificacion(Resultado r, int f, ModeloRecomendador mt, DatasetArbol ds,
                                      List<Interaccion> test) {
        List<Ejemplo> testEj = new ArrayList<>();
        for (Interaccion i : test) {
            testEj.add(new Ejemplo(ds.vectorDe(mt.perfiles.get(i.getIdUsuario()), i), puntuacion(i) >= 4.0));
        }
        if (testEj.isEmpty()) return;

        // Línea base: siempre la clase mayoritaria del entrenamiento
        int posTrain = 0;
        for (Ejemplo e : ds.ejemplos) if (e.positivo) posTrain++;
        boolean mayoritaria = posTrain * 2 >= ds.ejemplos.size();
        int ok = 0;
        for (Ejemplo e : testEj) if (e.positivo == mayoritaria) ok++;
        r.s(M_EXACTITUD, BASE).v[f] = 100.0 * ok / testEj.size();

        // Árbol propio
        ArbolDecision arbol = new ArbolDecision(ds.atributos, 5, 20, 0.001);
        arbol.entrenar(ds.ejemplos);
        int tp = 0, fp = 0, fn = 0, tn = 0;
        for (Ejemplo e : testEj) {
            boolean pred = arbol.probabilidad(e.x) >= 0.5;
            if (pred && e.positivo) tp++; else if (pred) fp++; else if (e.positivo) fn++; else tn++;
        }
        double prec = tp + fp == 0 ? 0 : 100.0 * tp / (tp + fp);
        double rec = tp + fn == 0 ? 0 : 100.0 * tp / (tp + fn);
        r.s(M_EXACTITUD, ARBOL_PROPIO).v[f] = 100.0 * (tp + tn) / testEj.size();
        r.s(M_PRECISION, ARBOL_PROPIO).v[f] = prec;
        r.s(M_SENSIBILIDAD, ARBOL_PROPIO).v[f] = rec;
        r.s(M_F1, ARBOL_PROPIO).v[f] = prec + rec == 0 ? 0 : 2 * prec * rec / (prec + rec);

        // J48 de Weka
        if (r.errorWeka == null) {
            try {
                double[] w = WekaJ48.evaluar(ds, ds.ejemplos, testEj, 20);
                r.s(M_EXACTITUD, J48).v[f] = w[0];
                r.s(M_PRECISION, J48).v[f] = w[1];
                r.s(M_SENSIBILIDAD, J48).v[f] = w[2];
                r.s(M_F1, J48).v[f] = w[3];
            } catch (Throwable t) {
                r.errorWeka = t.getClass().getSimpleName() + ": " + t.getMessage();
            }
        }
    }

    // ---- 2. Predicción de la puntuación: error RMSE y MAE ----
    private static void prediccionPuntuaciones(Resultado r, int f, ModeloRecomendador mt, List<Interaccion> test) {
        if (test.isEmpty()) return;
        double sumaG = 0; int nG = 0;
        Map<Integer, double[]> porPelicula = new HashMap<>();
        for (Perfil p : mt.perfiles.values()) {
            for (Map.Entry<Integer, Double> e : p.puntuaciones.entrySet()) {
                sumaG += e.getValue(); nG++;
                double[] a = porPelicula.computeIfAbsent(e.getKey(), x -> new double[2]);
                a[0] += e.getValue(); a[1]++;
            }
        }
        double global = nG == 0 ? 3.0 : sumaG / nG;

        FiltradoColaborativo fc = new FiltradoColaborativo(mt);
        Map<Integer, List<FiltradoColaborativo.Vecino>> cacheVec = new HashMap<>();
        String[] nombres = {"Media global", "Media del usuario", "Media de la película", "Filtrado colaborativo"};
        double[] se = new double[4], ae = new double[4];

        for (Interaccion i : test) {
            Perfil u = mt.perfiles.get(i.getIdUsuario());
            double real = puntuacion(i);
            double[] pred = new double[4];
            pred[0] = global;
            pred[1] = u.media;
            double[] pm = porPelicula.get(i.getIdPelicula());
            pred[2] = pm == null ? global : pm[0] / pm[1];
            List<FiltradoColaborativo.Vecino> vs = cacheVec.computeIfAbsent(u.id, id -> fc.vecinos(u, 30));
            Double c = fc.predecir(u, vs, i.getIdPelicula(), 1);
            pred[3] = c != null ? c : u.media;
            for (int m = 0; m < 4; m++) {
                double e = pred[m] - real;
                se[m] += e * e; ae[m] += Math.abs(e);
            }
        }
        for (int m = 0; m < 4; m++) {
            r.s(M_RMSE, nombres[m]).v[f] = Math.sqrt(se[m] / test.size());
            r.s(M_MAE, nombres[m]).v[f] = ae[m] / test.size();
        }
    }

    // ---- 3. Ranking Top-10: comparación entre recomendadores ----
    private static void ranking(Resultado r, int f, ModeloRecomendador mt, DatasetArbol ds,
                                List<Interaccion> test, long semilla) {
        Map<Integer, List<Interaccion>> porUsuario = new HashMap<>();
        for (Interaccion i : test) porUsuario.computeIfAbsent(i.getIdUsuario(), x -> new ArrayList<>()).add(i);

        Random rnd = new Random(semilla + f);
        RankingGeneral rg = new RankingGeneral(mt);
        FiltradoColaborativo fc = new FiltradoColaborativo(mt);
        RecomendadorPorContenido rc = new RecomendadorPorContenido(mt);
        RecomendadorHibrido hib = new RecomendadorHibrido(mt, 0.3, 30);
        ModeloArbol ma = ModeloArbol.entrenadoConTodo(ds, 5, 20);

        evaluarRanking(r, f, ALEATORIO, u -> {
            List<Integer> c = new ArrayList<>();
            for (Integer id : mt.catalogo.keySet()) if (!u.puntuaciones.containsKey(id)) c.add(id);
            Collections.shuffle(c, rnd);
            return c.size() > 10 ? c.subList(0, 10) : c;
        }, porUsuario, mt);

        evaluarRanking(r, f, ACTUAL, u -> {
            List<Integer> ids = new ArrayList<>();
            for (RankingGeneral.Fila x : rg.top(u, 10)) ids.add(x.idPelicula);
            return ids;
        }, porUsuario, mt);

        evaluarRanking(r, f, COLAB, u -> {
            List<Integer> ids = new ArrayList<>();
            for (FiltradoColaborativo.Recomendacion x : fc.recomendar(u, 30, 10, 2)) ids.add(x.idPelicula);
            return ids;
        }, porUsuario, mt);

        evaluarRanking(r, f, CARACT, u -> {
            List<Integer> ids = new ArrayList<>();
            for (RecomendadorPorContenido.Item x : rc.recomendar(u, 10)) ids.add(x.idPelicula);
            return ids;
        }, porUsuario, mt);

        evaluarRanking(r, f, HIBRIDO, u -> {
            List<Integer> ids = new ArrayList<>();
            for (RecomendadorHibrido.Item x : hib.recomendar(u, 10)) ids.add(x.idPelicula);
            return ids;
        }, porUsuario, mt);

        evaluarRanking(r, f, ARBOL, u -> {
            List<Integer> ids = new ArrayList<>();
            for (ModeloArbol.Item x : ma.recomendar(u, 10)) ids.add(x.idPelicula);
            return ids;
        }, porUsuario, mt);
    }

    private static void evaluarRanking(Resultado r, int f, String nombre, Recomendador rec,
                                       Map<Integer, List<Interaccion>> testPorUsuario, ModeloRecomendador mt) {
        double sumP = 0, sumR = 0, sumHit = 0, sumN = 0, sumMin = 0, sumCal = 0;
        int nEval = 0, nUsuarios = 0, nAciertos = 0;

        for (Map.Entry<Integer, List<Interaccion>> e : testPorUsuario.entrySet()) {
            Perfil u = mt.perfiles.get(e.getKey());
            if (u == null) continue;
            List<Integer> top = rec.top(u);

            Map<Integer, Interaccion> consumidas = new HashMap<>();
            int gustadas = 0;
            for (Interaccion i : e.getValue()) {
                consumidas.put(i.getIdPelicula(), i);
                if (puntuacion(i) >= 4.0) gustadas++;
            }

            int aciertosGustados = 0;
            double dcg = 0, minutos = 0;
            for (int pos = 0; pos < top.size(); pos++) {
                Interaccion c = consumidas.get(top.get(pos));
                if (c == null) continue;
                minutos += c.getMinutosVistos();
                sumCal += puntuacion(c);
                nAciertos++;
                if (puntuacion(c) >= 4.0) {
                    aciertosGustados++;
                    dcg += 1.0 / (Math.log(pos + 2) / Math.log(2));
                }
            }
            nUsuarios++;
            sumMin += minutos;

            if (gustadas > 0) {
                nEval++;
                sumP += aciertosGustados / 10.0;
                sumR += (double) aciertosGustados / gustadas;
                sumHit += aciertosGustados > 0 ? 1 : 0;
                double idcg = 0;
                for (int i = 0; i < Math.min(gustadas, 10); i++) idcg += 1.0 / (Math.log(i + 2) / Math.log(2));
                sumN += dcg / idcg;
            }
        }
        r.s(M_P10, nombre).v[f] = nEval == 0 ? Double.NaN : 100.0 * sumP / nEval;
        r.s(M_R10, nombre).v[f] = nEval == 0 ? Double.NaN : 100.0 * sumR / nEval;
        r.s(M_HIT, nombre).v[f] = nEval == 0 ? Double.NaN : 100.0 * sumHit / nEval;
        r.s(M_NDCG, nombre).v[f] = nEval == 0 ? Double.NaN : 100.0 * sumN / nEval;
        r.s(M_CALIF, nombre).v[f] = nAciertos == 0 ? Double.NaN : sumCal / nAciertos;
        r.s(M_MIN, nombre).v[f] = nUsuarios == 0 ? Double.NaN : sumMin / nUsuarios;
    }
}
