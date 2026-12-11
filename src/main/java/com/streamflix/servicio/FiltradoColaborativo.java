package com.streamflix.servicio;

import com.streamflix.modelo.Interaccion;
import com.streamflix.modelo.Perfil;

import java.util.*;

/**
 * Filtrado colaborativo basado en usuarios.
 *
 * Similitud: coseno sobre las puntuaciones centradas en la media de cada usuario
 * (equivale a una correlación ajustada). Predicción: media del usuario más el promedio
 * ponderado de las desviaciones de sus vecinos más parecidos.
 */
public class FiltradoColaborativo {

    public static class Vecino {
        public Perfil perfil;
        public double similitud;
        public int enComun;
    }

    public static class Recomendacion {
        public int idPelicula;
        public String titulo;
        public int anio;
        public String generos;
        public double prediccion;
        public int apoyo;           // cuántos vecinos la vieron
    }

    private final ModeloRecomendador modelo;
    /** Peso (0 a 1) del perfil de géneros en la similitud; el resto lo aporta la coincidencia de calificaciones. */
    private final double pesoPerfil;

    public FiltradoColaborativo(ModeloRecomendador modelo) {
        this(modelo, 0.5);
    }

    public FiltradoColaborativo(ModeloRecomendador modelo, double pesoPerfil) {
        this.modelo = modelo;
        this.pesoPerfil = pesoPerfil;
    }

    /**
     * Similitud final entre dos usuarios: mezcla la similitud por calificaciones
     * con la similitud entre sus perfiles de géneros.
     */
    public double similitud(Perfil a, Perfil b, int[] comun) {
        double porCalif = similitudCalificaciones(a, b, comun);
        if (pesoPerfil <= 0) return porCalif;
        double porPerfil = similitudPerfil(a, b);
        return (1 - pesoPerfil) * porCalif + pesoPerfil * porPerfil;
    }

    /** Coseno entre los vectores de afinidad por género (0 a 1). */
    public static double similitudPerfil(Perfil a, Perfil b) {
        double dot = 0, na = 0, nb = 0;
        for (int g = 0; g < 8; g++) {
            dot += a.afinidad[g] * b.afinidad[g];
            na += a.afinidad[g] * a.afinidad[g];
            nb += b.afinidad[g] * b.afinidad[g];
        }
        return (na == 0 || nb == 0) ? 0 : dot / Math.sqrt(na * nb);
    }

    /** Coseno sobre calificaciones centradas; escribe en comun[0] cuántas películas comparten. */
    public double similitudCalificaciones(Perfil a, Perfil b, int[] comun) {
        if (a.norma == 0 || b.norma == 0) { if (comun != null) comun[0] = 0; return 0; }
        Perfil chico = a.puntuaciones.size() <= b.puntuaciones.size() ? a : b;
        Perfil grande = chico == a ? b : a;
        double num = 0;
        int n = 0;
        for (Map.Entry<Integer, Double> e : chico.puntuaciones.entrySet()) {
            Double rg = grande.puntuaciones.get(e.getKey());
            if (rg != null) {
                num += (e.getValue() - chico.media) * (rg - grande.media);
                n++;
            }
        }
        if (comun != null) comun[0] = n;
        return num / (a.norma * b.norma);
    }

    /** Los k usuarios más parecidos (solo con similitud positiva). */
    public List<Vecino> vecinos(Perfil u, int k) {
        List<Vecino> lista = new ArrayList<>();
        int[] c = new int[1];
        for (Perfil otro : modelo.perfiles.values()) {
            if (otro.id == u.id) continue;
            double s = similitud(u, otro, c);
            if (s > 0) {
                Vecino v = new Vecino();
                v.perfil = otro;
                v.similitud = s;
                v.enComun = c[0];
                lista.add(v);
            }
        }
        lista.sort((p, q) -> Double.compare(q.similitud, p.similitud));
        return lista.size() > k ? new ArrayList<>(lista.subList(0, k)) : lista;
    }

    /** Predice la puntuación (1 a 5) que daría el usuario; null si hay poco apoyo. */
    public Double predecir(Perfil u, List<Vecino> vecinos, int idPelicula, int minApoyo) {
        double num = 0, den = 0;
        int apoyo = 0;
        for (Vecino v : vecinos) {
            Double r = v.perfil.puntuaciones.get(idPelicula);
            if (r != null) {
                num += v.similitud * (r - v.perfil.media);
                den += Math.abs(v.similitud);
                apoyo++;
            }
        }
        if (apoyo < minApoyo || den == 0) return null;
        double pred = u.media + num / den;
        return Math.max(1.0, Math.min(5.0, pred));
    }

    /** Top-n películas que el usuario aún no ha visto, ordenadas por puntuación predicha. */
    public List<Recomendacion> recomendar(Perfil u, int k, int n, int minApoyo) {
        List<Vecino> vecinos = vecinos(u, k);
        List<Recomendacion> res = new ArrayList<>();
        for (Map.Entry<Integer, Interaccion> e : modelo.catalogo.entrySet()) {
            int id = e.getKey();
            if (u.puntuaciones.containsKey(id)) continue;
            Double pred = predecir(u, vecinos, id, minApoyo);
            if (pred == null) continue;
            int apoyo = 0;
            for (Vecino v : vecinos) if (v.perfil.puntuaciones.containsKey(id)) apoyo++;
            Recomendacion r = new Recomendacion();
            r.idPelicula = id;
            r.titulo = e.getValue().getTitulo();
            r.anio = e.getValue().getAnio();
            r.generos = e.getValue().generosTexto();
            r.prediccion = pred;
            r.apoyo = apoyo;
            res.add(r);
        }
        res.sort((p, q) -> {
            int c = Double.compare(q.prediccion, p.prediccion);
            return c != 0 ? c : q.apoyo - p.apoyo;
        });
        return res.size() > n ? new ArrayList<>(res.subList(0, n)) : res;
    }
}
