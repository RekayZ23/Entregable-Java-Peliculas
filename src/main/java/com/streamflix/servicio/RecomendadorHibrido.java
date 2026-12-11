package com.streamflix.servicio;

import com.streamflix.modelo.Interaccion;
import com.streamflix.modelo.Perfil;

import java.util.*;

/**
 * Sistema híbrido: mezcla la predicción del filtrado colaborativo con la similitud
 * por características de la película.
 *
 *   puntaje = w * colaborativo + (1 - w) * contenido        (ambos escalados de 0 a 1)
 *
 * Si el filtrado colaborativo no tiene suficientes vecinos para una película
 * (película nueva o poco vista), usa el valor neutro 0.5 en su parte, de modo que
 * decide la parte de características.
 */
public class RecomendadorHibrido {

    public static class Item {
        public int idPelicula;
        public String titulo;
        public int anio;
        public String generos;
        public double puntaje;           // 0 a 1
        public Double prediccionCF;      // 1 a 5, null si no hubo apoyo suficiente
        public double similitudContenido;// -1 a 1
        public String motivos;
    }

    private final ModeloRecomendador modelo;
    private final FiltradoColaborativo colaborativo;
    private final RecomendadorPorContenido contenido;
    private final double pesoColaborativo;
    private final int k;

    public RecomendadorHibrido(ModeloRecomendador modelo, double pesoColaborativo, int k) {
        this.modelo = modelo;
        this.colaborativo = new FiltradoColaborativo(modelo);
        this.contenido = new RecomendadorPorContenido(modelo);
        this.pesoColaborativo = Math.max(0, Math.min(1, pesoColaborativo));
        this.k = k;
    }

    public List<Item> recomendar(Perfil u, int n) {
        List<FiltradoColaborativo.Vecino> vecinos = colaborativo.vecinos(u, k);
        Map<String, Double> gustos = contenido.perfilGustos(u);

        List<Item> res = new ArrayList<>();
        for (Map.Entry<Integer, Interaccion> e : modelo.catalogo.entrySet()) {
            int id = e.getKey();
            if (u.puntuaciones.containsKey(id)) continue;

            Double cf = colaborativo.predecir(u, vecinos, id, 2);
            double sim = contenido.similitud(gustos, id);
            double cfNorm = cf == null ? 0.5 : (cf - 1.0) / 4.0;
            double contNorm = (sim + 1.0) / 2.0;

            Item it = new Item();
            it.idPelicula = id;
            it.titulo = e.getValue().getTitulo();
            it.anio = e.getValue().getAnio();
            it.generos = e.getValue().generosTexto();
            it.prediccionCF = cf;
            it.similitudContenido = sim;
            it.puntaje = pesoColaborativo * cfNorm + (1 - pesoColaborativo) * contNorm;
            it.motivos = contenido.motivos(gustos, id);
            res.add(it);
        }
        res.sort((a, b) -> Double.compare(b.puntaje, a.puntaje));
        return res.size() > n ? new ArrayList<>(res.subList(0, n)) : res;
    }
}
