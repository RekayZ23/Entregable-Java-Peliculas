package com.streamflix.servicio;

import com.streamflix.modelo.Interaccion;

import java.util.HashMap;
import java.util.Map;

/**
 * Convierte una película en un vector de características (disperso):
 * géneros, director, década y duración. Cada grupo tiene su propio peso.
 */
public class Caracteristicas {

    public static final double PESO_GENERO = 1.0;
    public static final double PESO_DIRECTOR = 0.5;
    public static final double PESO_DECADA = 0.3;
    public static final double PESO_DURACION = 0.3;

    private Caracteristicas() { }

    public static Map<String, Double> vector(Interaccion peli) {
        Map<String, Double> v = new HashMap<>();
        int[] g = peli.vectorGeneros();
        for (int i = 0; i < g.length; i++) {
            if (g[i] == 1) v.put("gen:" + Interaccion.NOMBRES_GENEROS[i], PESO_GENERO);
        }
        v.put("dir:" + peli.getDirector(), PESO_DIRECTOR);
        v.put("dec:" + (peli.getAnio() / 10 * 10), PESO_DECADA);
        v.put("dur:" + categoriaDuracion(peli.getDuracionMin()), PESO_DURACION);
        return v;
    }

    public static String categoriaDuracion(int minutos) {
        if (minutos < 100) return "corta";
        if (minutos <= 140) return "media";
        return "larga";
    }

    /** Texto legible de una característica, por ejemplo "gen:Drama" -> "género Drama". */
    public static String describir(String clave) {
        int p = clave.indexOf(':');
        String tipo = clave.substring(0, p), valor = clave.substring(p + 1);
        switch (tipo) {
            case "gen": return "género " + valor;
            case "dir": return "director " + valor;
            case "dec": return "década de " + valor;
            default:    return "duración " + valor;
        }
    }
}
