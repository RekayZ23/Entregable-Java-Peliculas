package com.streamflix.servicio;

import com.streamflix.modelo.Interaccion;
import com.streamflix.modelo.Perfil;

import java.util.*;

/**
 * Sistema actual de StreamFlix: ranking general igual para todos los usuarios
 * (películas mejor puntuadas en promedio entre todos los suscriptores).
 */
public class RankingGeneral {

    public static class Fila {
        public int idPelicula;
        public String titulo;
        public int anio;
        public String generos;
        public double promedio;
        public int votos;
    }

    private final List<Fila> ranking = new ArrayList<>();

    public RankingGeneral(ModeloRecomendador modelo) {
        Map<Integer, double[]> acum = new HashMap<>();   // id -> {suma, votos}
        for (Perfil p : modelo.perfiles.values()) {
            for (Map.Entry<Integer, Double> e : p.puntuaciones.entrySet()) {
                double[] a = acum.computeIfAbsent(e.getKey(), x -> new double[2]);
                a[0] += e.getValue();
                a[1]++;
            }
        }
        for (Map.Entry<Integer, double[]> e : acum.entrySet()) {
            Interaccion c = modelo.catalogo.get(e.getKey());
            Fila f = new Fila();
            f.idPelicula = e.getKey();
            f.titulo = c.getTitulo();
            f.anio = c.getAnio();
            f.generos = c.generosTexto();
            f.votos = (int) e.getValue()[1];
            f.promedio = e.getValue()[0] / e.getValue()[1];
            ranking.add(f);
        }
        ranking.sort((a, b) -> {
            int c = Double.compare(b.promedio, a.promedio);
            return c != 0 ? c : b.votos - a.votos;
        });
    }

    /** Las n mejores películas del ranking que el usuario aún no ha visto. */
    public List<Fila> top(Perfil u, int n) {
        List<Fila> res = new ArrayList<>();
        for (Fila f : ranking) {
            if (u != null && u.puntuaciones.containsKey(f.idPelicula)) continue;
            res.add(f);
            if (res.size() == n) break;
        }
        return res;
    }
}
