package com.streamflix.modelo;

import java.util.HashMap;
import java.util.Map;

/**
 * Perfil de preferencias de un usuario, construido a partir de su historial.
 */
public class Perfil {

    public int id;
    public int edad;
    public String pais;
    public String suscripcion;

    /** Puntuación efectiva por película: la calificación, o 1 si abandonó la película. */
    public Map<Integer, Double> puntuaciones = new HashMap<>();

    // Acumuladores (se llenan al leer los datos)
    public double[] minutosGenero = new double[8];
    public double[] sumaPuntGenero = new double[8];
    public int[] vistasGenero = new int[8];
    public double minutosTotales;

    // Resultados (se calculan en finalizar())
    /** Fracción del tiempo visto en cada género (suma 1). */
    public double[] afinidad = new double[8];
    /** Puntuación promedio por género (0 si nunca vio el género). */
    public double[] puntuacionGenero = new double[8];
    public double media;
    public double norma;          // raíz de la suma de (r - media)^2, para la similitud
    public int peliculasVistas;
    public int segmento = -1;

    public void finalizar() {
        double total = 0;
        for (double m : minutosGenero) total += m;
        for (int g = 0; g < 8; g++) {
            afinidad[g] = total == 0 ? 0 : minutosGenero[g] / total;
            puntuacionGenero[g] = vistasGenero[g] == 0 ? 0 : sumaPuntGenero[g] / vistasGenero[g];
        }
        peliculasVistas = puntuaciones.size();
        double suma = 0;
        for (double r : puntuaciones.values()) suma += r;
        media = peliculasVistas == 0 ? 0 : suma / peliculasVistas;
        double ss = 0;
        for (double r : puntuaciones.values()) ss += (r - media) * (r - media);
        norma = Math.sqrt(ss);
    }

    public int generoFavorito() {
        int mejor = 0;
        for (int g = 1; g < 8; g++) if (afinidad[g] > afinidad[mejor]) mejor = g;
        return mejor;
    }

    public String nombreGeneroFavorito() {
        return Interaccion.NOMBRES_GENEROS[generoFavorito()];
    }
}
