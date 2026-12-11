package com.streamflix.servicio;

import java.util.*;

/**
 * Estructura jerárquica de las recomendaciones de un usuario:
 *
 *      Usuario  ->  Género principal  ->  Década  ->  Película
 *
 * Todas las operaciones sobre la estructura son recursivas.
 */
public class EstructuraRecomendaciones {

    public static class Nodo {
        public String etiqueta;
        public double puntaje = -1;           // solo las hojas (películas) lo tienen
        public List<Nodo> hijos = new ArrayList<>();
        public Nodo(String etiqueta) { this.etiqueta = etiqueta; }
        public boolean esPelicula() { return hijos.isEmpty() && puntaje >= 0; }
    }

    /** Agrupa las recomendaciones por género principal y por década. */
    public static Nodo construir(String raiz, List<ModeloArbol.Item> items) {
        Nodo r = new Nodo(raiz);
        Map<String, Nodo> generos = new LinkedHashMap<>();
        for (ModeloArbol.Item it : items) {
            String g = it.generos.contains(",") ? it.generos.substring(0, it.generos.indexOf(',')) : it.generos;
            Nodo ng = generos.computeIfAbsent(g, Nodo::new);
            String dec = (it.anio / 10 * 10) + "s";
            Nodo nd = null;
            for (Nodo h : ng.hijos) if (h.etiqueta.equals(dec)) nd = h;
            if (nd == null) { nd = new Nodo(dec); ng.hijos.add(nd); }
            Nodo np = new Nodo(it.titulo + " (" + it.anio + ")");
            np.puntaje = it.probabilidad;
            nd.hijos.add(np);
        }
        r.hijos.addAll(generos.values());
        return r;
    }

    /** Cuenta las películas (hojas) bajo un nodo. */
    public static int contarPeliculas(Nodo n) {
        if (n.hijos.isEmpty()) return n.esPelicula() ? 1 : 0;
        int total = 0;
        for (Nodo h : n.hijos) total += contarPeliculas(h);
        return total;
    }

    /** Mejor puntaje encontrado en cualquier película bajo el nodo. */
    public static double mejorPuntaje(Nodo n) {
        double mejor = n.esPelicula() ? n.puntaje : -1;
        for (Nodo h : n.hijos) mejor = Math.max(mejor, mejorPuntaje(h));
        return mejor;
    }

    public static int profundidad(Nodo n) {
        int max = 0;
        for (Nodo h : n.hijos) max = Math.max(max, profundidad(h));
        return n.hijos.isEmpty() ? 0 : 1 + max;
    }

    /** Dibuja la jerarquía como listas HTML anidadas, ordenando cada nivel por mejor puntaje. */
    public static String aHtml(Nodo n) {
        StringBuilder sb = new StringBuilder();
        if (n.esPelicula()) {
            sb.append("<li><span class='hoja si'>").append(Html.esc(n.etiqueta))
              .append(" · ").append(Math.round(100 * n.puntaje)).append("%</span></li>");
            return sb.toString();
        }
        List<Nodo> orden = new ArrayList<>(n.hijos);
        orden.sort((a, b) -> Double.compare(mejorPuntaje(b), mejorPuntaje(a)));
        sb.append("<li><span class='pregunta'>").append(Html.esc(n.etiqueta)).append("</span> ")
          .append("<small class='no'>").append(contarPeliculas(n)).append(" película(s)</small><ul>");
        for (Nodo h : orden) sb.append(aHtml(h));                                  // llamada recursiva
        sb.append("</ul></li>");
        return sb.toString();
    }
}
