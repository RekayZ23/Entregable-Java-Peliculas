package com.streamflix.servicio;

import com.streamflix.modelo.Interaccion;

import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * Identificación de patrones y correlaciones en el comportamiento de los usuarios.
 */
public class Patrones {

    private Patrones() { }

    // =====================================================================
    //  Clases de resultado
    // =====================================================================

    /** Estadísticas de un género. */
    public static class FilaGenero {
        public String genero;
        public int vistas;
        public int calificadas;
        public double promedio;          // calificación promedio
        public double pctCompletadas;    // % de visualizaciones completadas
    }

    /** Porcentaje de visualizaciones de cada género dentro de un grupo (edad, país...). */
    public static class FilaGrupo {
        public String grupo;
        public int total;
        public int[] conteo = new int[8];
        public FilaGrupo(String grupo) { this.grupo = grupo; }
        public double pct(int g) { return total == 0 ? 0 : 100.0 * conteo[g] / total; }
    }

    /** Comportamiento medio de una categoría (dispositivo, suscripción...). */
    public static class FilaSimple {
        public String etiqueta;
        public int n;
        public double minutosPromedio;
        public double pctVisto;
        public double pctCompletadas;
        public double calificacionPromedio;
    }

    /** Coeficiente de correlación de Pearson entre dos variables. */
    public static class Correlacion {
        public String variables;
        public double r;
        public int n;

        public String fuerza() {
            double a = Math.abs(r);
            String f = a < 0.10 ? "Nula o muy débil" : a < 0.30 ? "Débil" : a < 0.50 ? "Moderada" : "Fuerte";
            if (a < 0.10) return f;
            return f + (r > 0 ? " (positiva)" : " (negativa)");
        }
    }

    // =====================================================================
    //  1. Estadísticas por género
    // =====================================================================

    public static List<FilaGenero> porGenero(List<Interaccion> datos) {
        List<FilaGenero> res = new ArrayList<>();
        for (int g = 0; g < 8; g++) {
            FilaGenero f = new FilaGenero();
            f.genero = Interaccion.NOMBRES_GENEROS[g];
            double suma = 0;
            int completadas = 0;
            for (Interaccion i : datos) {
                if (i.vectorGeneros()[g] == 0) continue;
                f.vistas++;
                if (i.isCompletada()) completadas++;
                if (i.getCalificacion() != null) { f.calificadas++; suma += i.getCalificacion(); }
            }
            f.promedio = f.calificadas == 0 ? 0 : suma / f.calificadas;
            f.pctCompletadas = f.vistas == 0 ? 0 : 100.0 * completadas / f.vistas;
            res.add(f);
        }
        return res;
    }

    // =====================================================================
    //  2. Género preferido por grupo (edad, país)
    // =====================================================================

    public static final List<String> GRUPOS_EDAD =
            Arrays.asList("Menos de 18", "18-25", "26-35", "36-50", "51 o más");

    public static String grupoEdad(int edad) {
        if (edad < 18) return GRUPOS_EDAD.get(0);
        if (edad <= 25) return GRUPOS_EDAD.get(1);
        if (edad <= 35) return GRUPOS_EDAD.get(2);
        if (edad <= 50) return GRUPOS_EDAD.get(3);
        return GRUPOS_EDAD.get(4);
    }

    public static List<FilaGrupo> generoPorEdad(List<Interaccion> datos) {
        return generoPor(datos, i -> grupoEdad(i.getEdad()), GRUPOS_EDAD);
    }

    public static List<FilaGrupo> generoPorPais(List<Interaccion> datos) {
        return generoPor(datos, Interaccion::getPais, null);
    }

    private static List<FilaGrupo> generoPor(List<Interaccion> datos,
                                             Function<Interaccion, String> clave,
                                             List<String> orden) {
        Map<String, FilaGrupo> mapa = (orden == null) ? new TreeMap<>() : new LinkedHashMap<>();
        if (orden != null) for (String o : orden) mapa.put(o, new FilaGrupo(o));
        for (Interaccion i : datos) {
            FilaGrupo f = mapa.computeIfAbsent(clave.apply(i), FilaGrupo::new);
            f.total++;
            int[] v = i.vectorGeneros();
            for (int g = 0; g < 8; g++) f.conteo[g] += v[g];
        }
        return new ArrayList<>(mapa.values());
    }

    // =====================================================================
    //  3. Comportamiento por dispositivo / suscripción
    // =====================================================================

    public static List<FilaSimple> porDispositivo(List<Interaccion> datos) {
        return porCategoria(datos, Interaccion::getDispositivo);
    }

    public static List<FilaSimple> porSuscripcion(List<Interaccion> datos) {
        return porCategoria(datos, Interaccion::getTipoSuscripcion);
    }

    private static List<FilaSimple> porCategoria(List<Interaccion> datos, Function<Interaccion, String> clave) {
        Map<String, List<Interaccion>> grupos = new TreeMap<>();
        for (Interaccion i : datos) grupos.computeIfAbsent(clave.apply(i), k -> new ArrayList<>()).add(i);

        List<FilaSimple> res = new ArrayList<>();
        for (Map.Entry<String, List<Interaccion>> e : grupos.entrySet()) {
            FilaSimple f = new FilaSimple();
            f.etiqueta = e.getKey();
            f.n = e.getValue().size();
            double min = 0, pct = 0, sumaCal = 0;
            int comp = 0, nCal = 0;
            for (Interaccion i : e.getValue()) {
                min += i.getMinutosVistos();
                pct += porcentajeVisto(i);
                if (i.isCompletada()) comp++;
                if (i.getCalificacion() != null) { nCal++; sumaCal += i.getCalificacion(); }
            }
            f.minutosPromedio = min / f.n;
            f.pctVisto = pct / f.n;
            f.pctCompletadas = 100.0 * comp / f.n;
            f.calificacionPromedio = nCal == 0 ? 0 : sumaCal / nCal;
            res.add(f);
        }
        return res;
    }

    // =====================================================================
    //  4. Correlaciones de Pearson
    // =====================================================================

    public static double porcentajeVisto(Interaccion i) {
        return i.getDuracionMin() == 0 ? 0 : 100.0 * i.getMinutosVistos() / i.getDuracionMin();
    }

    public static List<Correlacion> correlaciones(List<Interaccion> datos) {
        List<Correlacion> res = new ArrayList<>();
        Predicate<Interaccion> todas = i -> true;
        Predicate<Interaccion> calificadas = i -> i.getCalificacion() != null;

        res.add(corr("Edad del usuario vs Calificación", datos, calificadas,
                i -> i.getEdad(), i -> i.getCalificacion()));
        res.add(corr("Edad del usuario vs Minutos vistos", datos, todas,
                i -> i.getEdad(), i -> i.getMinutosVistos()));
        res.add(corr("Año de la película vs Calificación", datos, calificadas,
                i -> i.getAnio(), i -> i.getCalificacion()));
        res.add(corr("Duración de la película vs % visto", datos, todas,
                i -> i.getDuracionMin(), i -> porcentajeVisto(i)));
        res.add(corr("Calificación vs Minutos vistos", datos, calificadas,
                i -> i.getCalificacion(), i -> i.getMinutosVistos()));
        res.add(corr("Calificación vs % visto", datos, calificadas,
                i -> i.getCalificacion(), i -> porcentajeVisto(i)));
        return res;
    }

    private static Correlacion corr(String nombre, List<Interaccion> datos, Predicate<Interaccion> filtro,
                                    ToDoubleFunction<Interaccion> fx, ToDoubleFunction<Interaccion> fy) {
        List<Interaccion> sel = new ArrayList<>();
        for (Interaccion i : datos) if (filtro.test(i)) sel.add(i);
        double[] x = new double[sel.size()];
        double[] y = new double[sel.size()];
        for (int k = 0; k < sel.size(); k++) {
            x[k] = fx.applyAsDouble(sel.get(k));
            y[k] = fy.applyAsDouble(sel.get(k));
        }
        Correlacion c = new Correlacion();
        c.variables = nombre;
        c.n = sel.size();
        c.r = pearson(x, y);
        return c;
    }

    /** r = cov(x,y) / (desv(x) * desv(y)). Devuelve 0 si no se puede calcular. */
    public static double pearson(double[] x, double[] y) {
        int n = x.length;
        if (n < 2) return 0;
        double mx = 0, my = 0;
        for (int k = 0; k < n; k++) { mx += x[k]; my += y[k]; }
        mx /= n; my /= n;
        double sxy = 0, sxx = 0, syy = 0;
        for (int k = 0; k < n; k++) {
            double dx = x[k] - mx, dy = y[k] - my;
            sxy += dx * dy; sxx += dx * dx; syy += dy * dy;
        }
        if (sxx == 0 || syy == 0) return 0;
        return sxy / Math.sqrt(sxx * syy);
    }

    // =====================================================================
    //  5. Hallazgos principales (texto generado a partir de los resultados)
    // =====================================================================

    public static List<String> hallazgos(List<Interaccion> datos) {
        List<String> h = new ArrayList<>();
        if (datos.isEmpty()) return h;

        List<FilaGenero> gen = porGenero(datos);
        FilaGenero masVisto = Collections.max(gen, Comparator.comparingInt(f -> f.vistas));
        FilaGenero mejor = Collections.max(gen, Comparator.comparingDouble(f -> f.promedio));
        FilaGenero peor = Collections.min(gen, Comparator.comparingDouble(f -> f.promedio));
        h.add("El género más visto es " + masVisto.genero + " (" + masVisto.vistas + " visualizaciones).");
        h.add("El género mejor calificado es " + mejor.genero + " (promedio " + dec(mejor.promedio, 2)
                + ") y el peor calificado es " + peor.genero + " (" + dec(peor.promedio, 2) + ").");

        List<FilaSimple> disp = porDispositivo(datos);
        FilaSimple d = Collections.max(disp, Comparator.comparingDouble(f -> f.pctCompletadas));
        h.add("El dispositivo con mayor tasa de películas completadas es " + d.etiqueta
                + " (" + dec(d.pctCompletadas, 1) + "%).");

        List<Correlacion> cs = correlaciones(datos);
        Correlacion fuerte = Collections.max(cs, Comparator.comparingDouble(c -> Math.abs(c.r)));
        h.add("La correlación más fuerte es «" + fuerte.variables + "» con r = " + dec(fuerte.r, 3)
                + " (" + fuerte.fuerza().toLowerCase() + ").");

        Correlacion edad = cs.get(0);
        if (Math.abs(edad.r) < 0.10) {
            h.add("La edad prácticamente no explica la calificación (r = " + dec(edad.r, 3)
                    + "), así que el perfil demográfico por sí solo no basta para recomendar.");
        } else {
            h.add("La edad guarda una relación " + edad.fuerza().toLowerCase() + " con la calificación (r = "
                    + dec(edad.r, 3) + ").");
        }
        return h;
    }

    private static String dec(double v, int d) {
        return String.format(Locale.US, "%." + d + "f", v);
    }
}
