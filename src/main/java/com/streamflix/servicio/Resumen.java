package com.streamflix.servicio;

import com.streamflix.modelo.Interaccion;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Estadísticas generales de los datos, para el panel de inicio.
 */
public class Resumen {

    public int totalFilas;
    public int usuarios;
    public int peliculas;
    public double calificacionPromedio;
    public double porcentajeCompletadas;
    public long horasVistas;
    /** Visualizaciones por género (mismo orden que Interaccion.NOMBRES_GENEROS). */
    public int[] vistasPorGenero = new int[8];

    public static Resumen de(List<Interaccion> datos) {
        Resumen r = new Resumen();
        Set<Integer> us = new HashSet<>();
        Set<Integer> pe = new HashSet<>();
        long sumaCal = 0, nCal = 0, completadas = 0, minutos = 0;

        for (Interaccion i : datos) {
            us.add(i.getIdUsuario());
            pe.add(i.getIdPelicula());
            if (i.getCalificacion() != null) { sumaCal += i.getCalificacion(); nCal++; }
            if (i.isCompletada()) completadas++;
            minutos += i.getMinutosVistos();
            int[] g = i.vectorGeneros();
            for (int k = 0; k < 8; k++) r.vistasPorGenero[k] += g[k];
        }
        r.totalFilas = datos.size();
        r.usuarios = us.size();
        r.peliculas = pe.size();
        r.calificacionPromedio = nCal == 0 ? 0 : (double) sumaCal / nCal;
        r.porcentajeCompletadas = datos.isEmpty() ? 0 : 100.0 * completadas / datos.size();
        r.horasVistas = minutos / 60;
        return r;
    }
}
