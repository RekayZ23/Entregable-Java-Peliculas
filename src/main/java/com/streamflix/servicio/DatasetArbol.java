package com.streamflix.servicio;

import com.streamflix.modelo.Interaccion;
import com.streamflix.modelo.Perfil;
import com.streamflix.servicio.ArbolDecision.Atributo;
import com.streamflix.servicio.ArbolDecision.Ejemplo;

import java.sql.SQLException;
import java.util.*;

/**
 * Convierte las interacciones en ejemplos para el árbol de decisión.
 *
 * Cada ejemplo es un par (usuario, película) y la clase es "le gusta" si la puntuación
 * efectiva fue 4 o 5. Las variables de afinidad del usuario se calculan SIN contar la
 * propia película del ejemplo (así el modelo no "ve" la respuesta).
 */
public class DatasetArbol {

    public final List<Atributo> atributos = new ArrayList<>();
    public final List<Ejemplo> ejemplos = new ArrayList<>();
    public final ModeloRecomendador modelo;
    /** Dispositivo más usado por cada usuario (índice de categoría). */
    public final Map<Integer, Integer> dispositivoHabitual = new HashMap<>();
    /** Puntuación promedio global de cada película (sirve para desempatar). */
    public final Map<Integer, Double> promedioPelicula = new HashMap<>();

    private static final int IDX_DISP = 3;

    // ---- caché ----
    private static List<Interaccion> baseCache;
    private static DatasetArbol cache;

    public static synchronized DatasetArbol obtener() throws SQLException {
        List<Interaccion> datos = Datos.obtener();
        if (datos != baseCache) {
            cache = new DatasetArbol(datos, ModeloRecomendador.obtener());
            baseCache = datos;
        }
        return cache;
    }

    public DatasetArbol(List<Interaccion> datos, ModeloRecomendador modelo) {
        this.modelo = modelo;

        TreeSet<String> paises = new TreeSet<>(), suscs = new TreeSet<>(), disps = new TreeSet<>();
        for (Interaccion i : datos) {
            paises.add(i.getPais()); suscs.add(i.getTipoSuscripcion()); disps.add(i.getDispositivo());
        }
        List<String> lPaises = new ArrayList<>(paises), lSuscs = new ArrayList<>(suscs), lDisps = new ArrayList<>(disps);

        atributos.add(new Atributo("edad", false, null));                 // 0
        atributos.add(new Atributo("pais", true, lPaises));               // 1
        atributos.add(new Atributo("suscripcion", true, lSuscs));         // 2
        atributos.add(new Atributo("dispositivo", true, lDisps));         // 3
        atributos.add(new Atributo("duracion_min", false, null));         // 4
        atributos.add(new Atributo("anio", false, null));                 // 5
        for (String g : Interaccion.NOMBRES_GENEROS) atributos.add(new Atributo("g_" + g, false, null)); // 6..13
        atributos.add(new Atributo("afinidad_genero", false, null));      // 14
        atributos.add(new Atributo("puntuacion_genero", false, null));    // 15

        // dispositivo habitual por usuario
        Map<Integer, int[]> contDisp = new HashMap<>();
        for (Interaccion i : datos) {
            int[] c = contDisp.computeIfAbsent(i.getIdUsuario(), x -> new int[lDisps.size()]);
            c[lDisps.indexOf(i.getDispositivo())]++;
        }
        for (Map.Entry<Integer, int[]> e : contDisp.entrySet()) {
            int mejor = 0;
            for (int c = 1; c < e.getValue().length; c++) if (e.getValue()[c] > e.getValue()[mejor]) mejor = c;
            dispositivoHabitual.put(e.getKey(), mejor);
        }

        // promedio global por película
        Map<Integer, double[]> acum = new HashMap<>();
        for (Perfil p : modelo.perfiles.values()) {
            for (Map.Entry<Integer, Double> e : p.puntuaciones.entrySet()) {
                double[] a = acum.computeIfAbsent(e.getKey(), x -> new double[2]);
                a[0] += e.getValue(); a[1]++;
            }
        }
        for (Map.Entry<Integer, double[]> e : acum.entrySet()) promedioPelicula.put(e.getKey(), e.getValue()[0] / e.getValue()[1]);

        // ejemplos
        for (Interaccion i : datos) {
            Perfil p = modelo.perfiles.get(i.getIdUsuario());
            double punt = i.getCalificacion() != null ? i.getCalificacion() : 1.0;
            double[] x = vector(p, i, lPaises.indexOf(i.getPais()), lSuscs.indexOf(i.getTipoSuscripcion()),
                    lDisps.indexOf(i.getDispositivo()), true, i.getMinutosVistos(), punt);
            ejemplos.add(new Ejemplo(x, punt >= 4.0));
        }
    }

    /** Vector de atributos de una película que el usuario aún no ha visto (para recomendar). */
    public double[] vectorParaRecomendar(Perfil u, Interaccion peli) {
        int ip = atributos.get(1).categorias.indexOf(u.pais);
        int is = atributos.get(2).categorias.indexOf(u.suscripcion);
        Integer id = dispositivoHabitual.get(u.id);
        return vector(u, peli, ip < 0 ? 0 : ip, is < 0 ? 0 : is, id == null ? 0 : id, false, 0, 0);
    }

    /** Vector de una interacción real que NO formó parte del entrenamiento (validación). */
    public double[] vectorDe(Perfil u, Interaccion i) {
        int ip = atributos.get(1).categorias.indexOf(i.getPais());
        int is = atributos.get(2).categorias.indexOf(i.getTipoSuscripcion());
        int id = atributos.get(3).categorias.indexOf(i.getDispositivo());
        return vector(u, i, Math.max(0, ip), Math.max(0, is), Math.max(0, id), false, 0, 0);
    }

    private double[] vector(Perfil p, Interaccion peli, int pais, int susc, int disp,
                            boolean excluir, double minutos, double punt) {
        int[] f = peli.vectorGeneros();
        double[] min = p.minutosGenero.clone(), sum = p.sumaPuntGenero.clone();
        int[] vis = p.vistasGenero.clone();
        if (excluir) {
            for (int g = 0; g < 8; g++) if (f[g] == 1) { min[g] -= minutos; sum[g] -= punt; vis[g]--; }
        }
        double total = 0;
        for (int g = 0; g < 8; g++) { min[g] = Math.max(0, min[g]); total += min[g]; }

        double afin = 0, pg = 0;
        int ng = 0;
        for (int g = 0; g < 8; g++) {
            if (f[g] != 1) continue;
            ng++;
            afin += total == 0 ? 0 : min[g] / total;
            pg += vis[g] > 0 ? sum[g] / vis[g] : 3.0;
        }
        if (ng > 0) { afin /= ng; pg /= ng; } else { pg = 3.0; }

        double[] x = new double[atributos.size()];
        x[0] = p.edad;
        x[1] = pais; x[2] = susc; x[3] = disp;
        x[4] = peli.getDuracionMin();
        x[5] = peli.getAnio();
        for (int g = 0; g < 8; g++) x[6 + g] = f[g];
        x[14] = afin;
        x[15] = pg;
        return x;
    }

    public double porcentajePositivos() {
        int c = 0;
        for (Ejemplo e : ejemplos) if (e.positivo) c++;
        return ejemplos.isEmpty() ? 0 : 100.0 * c / ejemplos.size();
    }
}
