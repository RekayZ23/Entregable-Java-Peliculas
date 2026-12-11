package com.streamflix.servicio;

import com.streamflix.modelo.Interaccion;
import com.streamflix.modelo.Perfil;

import java.util.*;

/**
 * Recomendación basada en las características de las películas.
 *
 * Perfil de gustos del usuario = suma de los vectores de las películas que vio,
 * ponderados por (puntuación - 3): lo que le gustó suma y lo que rechazó resta.
 * Cada película no vista se ordena por la similitud coseno con ese perfil.
 */
public class RecomendadorPorContenido {

    public static class Item {
        public int idPelicula;
        public String titulo;
        public int anio;
        public String generos;
        public double similitud;     // coseno, de -1 a 1
        public String motivos;
    }

    private final ModeloRecomendador modelo;
    private final Map<Integer, Map<String, Double>> vectores = new HashMap<>();

    public RecomendadorPorContenido(ModeloRecomendador modelo) {
        this.modelo = modelo;
        for (Map.Entry<Integer, Interaccion> e : modelo.catalogo.entrySet()) {
            vectores.put(e.getKey(), Caracteristicas.vector(e.getValue()));
        }
    }

    /** Pesos por característica que resumen lo que le gusta (o no) al usuario. */
    public Map<String, Double> perfilGustos(Perfil u) {
        Map<String, Double> gustos = new HashMap<>();
        for (Map.Entry<Integer, Double> e : u.puntuaciones.entrySet()) {
            Map<String, Double> v = vectores.get(e.getKey());
            if (v == null) continue;
            double w = e.getValue() - 3.0;
            for (Map.Entry<String, Double> f : v.entrySet()) {
                gustos.merge(f.getKey(), w * f.getValue(), Double::sum);
            }
        }
        return gustos;
    }

    public double similitud(Map<String, Double> gustos, int idPelicula) {
        Map<String, Double> v = vectores.get(idPelicula);
        if (v == null) return 0;
        double dot = 0, ng = 0, nv = 0;
        for (double x : gustos.values()) ng += x * x;
        for (Map.Entry<String, Double> f : v.entrySet()) {
            nv += f.getValue() * f.getValue();
            Double g = gustos.get(f.getKey());
            if (g != null) dot += g * f.getValue();
        }
        return (ng == 0 || nv == 0) ? 0 : dot / Math.sqrt(ng * nv);
    }

    /** Las tres características de la película que más pesan a favor del usuario. */
    public String motivos(Map<String, Double> gustos, int idPelicula) {
        Map<String, Double> v = vectores.get(idPelicula);
        if (v == null) return "";
        List<Map.Entry<String, Double>> aportes = new ArrayList<>();
        for (Map.Entry<String, Double> f : v.entrySet()) {
            Double g = gustos.get(f.getKey());
            if (g != null && g > 0) aportes.add(new AbstractMap.SimpleEntry<>(f.getKey(), g * f.getValue()));
        }
        aportes.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(3, aportes.size()); i++) {
            if (i > 0) sb.append(", ");
            sb.append(Caracteristicas.describir(aportes.get(i).getKey()));
        }
        return sb.toString();
    }

    public List<Item> recomendar(Perfil u, int n) {
        Map<String, Double> gustos = perfilGustos(u);
        List<Item> res = new ArrayList<>();
        for (Map.Entry<Integer, Interaccion> e : modelo.catalogo.entrySet()) {
            int id = e.getKey();
            if (u.puntuaciones.containsKey(id)) continue;
            Item it = new Item();
            it.idPelicula = id;
            it.titulo = e.getValue().getTitulo();
            it.anio = e.getValue().getAnio();
            it.generos = e.getValue().generosTexto();
            it.similitud = similitud(gustos, id);
            it.motivos = motivos(gustos, id);
            res.add(it);
        }
        res.sort((a, b) -> Double.compare(b.similitud, a.similitud));
        return res.size() > n ? new ArrayList<>(res.subList(0, n)) : res;
    }
}
