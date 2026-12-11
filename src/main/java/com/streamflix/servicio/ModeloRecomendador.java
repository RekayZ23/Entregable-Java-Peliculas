package com.streamflix.servicio;

import com.streamflix.modelo.Interaccion;
import com.streamflix.modelo.Perfil;

import java.sql.SQLException;
import java.util.*;

/**
 * Perfiles de usuario, catálogo de películas y segmentos (k-means).
 */
public class ModeloRecomendador {

    public final Map<Integer, Perfil> perfiles = new TreeMap<>();
    public final Map<Integer, Interaccion> catalogo = new TreeMap<>();

    // Segmentos de usuarios
    public int k;
    public double[][] centroides = new double[0][];
    public int[] tamano = new int[0];
    public double[] edadMedia = new double[0];
    public String[] nombreSegmento = new String[0];

    // ---- Caché para las páginas web ----
    private static List<Interaccion> baseCache;
    private static ModeloRecomendador modeloCache;

    public static synchronized ModeloRecomendador obtener() throws SQLException {
        List<Interaccion> datos = Datos.obtener();
        if (datos != baseCache) {
            modeloCache = de(datos, 8);
            baseCache = datos;
        }
        return modeloCache;
    }

    /** Construye el modelo. Con k = 0 no calcula segmentos (útil en la validación cruzada). */
    public static ModeloRecomendador de(List<Interaccion> datos, int k) {
        ModeloRecomendador m = new ModeloRecomendador();

        for (Interaccion i : datos) {
            Perfil p = m.perfiles.get(i.getIdUsuario());
            if (p == null) {
                p = new Perfil();
                p.id = i.getIdUsuario();
                p.edad = i.getEdad();
                p.pais = i.getPais();
                p.suscripcion = i.getTipoSuscripcion();
                m.perfiles.put(p.id, p);
            }
            m.catalogo.putIfAbsent(i.getIdPelicula(), i);

            double punt = i.getCalificacion() != null ? i.getCalificacion() : 1.0; // abandono = 1
            p.puntuaciones.put(i.getIdPelicula(), punt);
            p.minutosTotales += i.getMinutosVistos();
            int[] v = i.vectorGeneros();
            for (int g = 0; g < 8; g++) {
                if (v[g] == 1) {
                    p.minutosGenero[g] += i.getMinutosVistos();
                    p.sumaPuntGenero[g] += punt;
                    p.vistasGenero[g]++;
                }
            }
        }
        for (Perfil p : m.perfiles.values()) p.finalizar();

        if (k > 0 && m.perfiles.size() >= k) m.segmentar(k);
        return m;
    }

    private void segmentar(int kSolicitado) {
        List<Perfil> lista = new ArrayList<>(perfiles.values());
        double[][] x = new double[lista.size()][];
        for (int i = 0; i < x.length; i++) x[i] = lista.get(i).afinidad;

        KMeans.Resultado res = KMeans.ejecutar(x, kSolicitado, 100, 10, 42L);
        k = res.centroides.length;

        // Reordenar los segmentos del más grande al más pequeño
        int[] cuenta = new int[k];
        for (int a : res.asignacion) cuenta[a]++;
        Integer[] orden = new Integer[k];
        for (int i = 0; i < k; i++) orden[i] = i;
        Arrays.sort(orden, (a, b) -> cuenta[b] - cuenta[a]);
        int[] nuevo = new int[k];
        for (int i = 0; i < k; i++) nuevo[orden[i]] = i;

        centroides = new double[k][];
        for (int i = 0; i < k; i++) centroides[nuevo[i]] = res.centroides[i];
        tamano = new int[k];
        edadMedia = new double[k];
        for (int i = 0; i < lista.size(); i++) {
            int s = nuevo[res.asignacion[i]];
            lista.get(i).segmento = s;
            tamano[s]++;
            edadMedia[s] += lista.get(i).edad;
        }
        nombreSegmento = new String[k];
        for (int s = 0; s < k; s++) {
            if (tamano[s] > 0) edadMedia[s] /= tamano[s];
            nombreSegmento[s] = "Segmento " + (s + 1) + " · " + dosGeneros(centroides[s]);
        }
    }

    private static String dosGeneros(double[] c) {
        Integer[] idx = new Integer[c.length];
        for (int i = 0; i < idx.length; i++) idx[i] = i;
        Arrays.sort(idx, (a, b) -> Double.compare(c[b], c[a]));
        return Interaccion.NOMBRES_GENEROS[idx[0]] + " / " + Interaccion.NOMBRES_GENEROS[idx[1]];
    }
}
