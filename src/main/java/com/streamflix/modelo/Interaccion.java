package com.streamflix.modelo;

import java.time.LocalDate;

/**
 * Una fila de la tabla Interacciones: un usuario viendo una película.
 */
public class Interaccion {

    // Usuario
    private int idUsuario;
    private int edad;
    private String pais;
    private String tipoSuscripcion;

    // Película
    private int idPelicula;
    private String titulo;
    private int anio;
    private int duracionMin;
    private String director;
    private boolean accion, comedia, drama, terror, cienciaFiccion, romance, animacion, documental;

    // Interacción
    private Integer calificacion;      // null si abandonó la película
    private int minutosVistos;
    private boolean completada;
    private String dispositivo;
    private String origenRecomendacion;
    private LocalDate fechaVisualizacion;

    public Interaccion() { }

    /** Devuelve los 8 géneros de la película como vector 0/1. */
    public int[] vectorGeneros() {
        return new int[] {
            accion ? 1 : 0, comedia ? 1 : 0, drama ? 1 : 0, terror ? 1 : 0,
            cienciaFiccion ? 1 : 0, romance ? 1 : 0, animacion ? 1 : 0, documental ? 1 : 0
        };
    }

    /** Géneros de la película como texto, por ejemplo "Accion, Drama". */
    public String generosTexto() {
        int[] v = vectorGeneros();
        StringBuilder sb = new StringBuilder();
        for (int g = 0; g < v.length; g++) {
            if (v[g] == 1) { if (sb.length() > 0) sb.append(", "); sb.append(NOMBRES_GENEROS[g]); }
        }
        return sb.toString();
    }

    public static final String[] NOMBRES_GENEROS = {
        "Accion", "Comedia", "Drama", "Terror", "CienciaFiccion", "Romance", "Animacion", "Documental"
    };

    // ---------- Getters y setters ----------
    public int getIdUsuario() { return idUsuario; }
    public void setIdUsuario(int idUsuario) { this.idUsuario = idUsuario; }
    public int getEdad() { return edad; }
    public void setEdad(int edad) { this.edad = edad; }
    public String getPais() { return pais; }
    public void setPais(String pais) { this.pais = pais; }
    public String getTipoSuscripcion() { return tipoSuscripcion; }
    public void setTipoSuscripcion(String tipoSuscripcion) { this.tipoSuscripcion = tipoSuscripcion; }
    public int getIdPelicula() { return idPelicula; }
    public void setIdPelicula(int idPelicula) { this.idPelicula = idPelicula; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public int getAnio() { return anio; }
    public void setAnio(int anio) { this.anio = anio; }
    public int getDuracionMin() { return duracionMin; }
    public void setDuracionMin(int duracionMin) { this.duracionMin = duracionMin; }
    public String getDirector() { return director; }
    public void setDirector(String director) { this.director = director; }
    public boolean isAccion() { return accion; }
    public void setAccion(boolean accion) { this.accion = accion; }
    public boolean isComedia() { return comedia; }
    public void setComedia(boolean comedia) { this.comedia = comedia; }
    public boolean isDrama() { return drama; }
    public void setDrama(boolean drama) { this.drama = drama; }
    public boolean isTerror() { return terror; }
    public void setTerror(boolean terror) { this.terror = terror; }
    public boolean isCienciaFiccion() { return cienciaFiccion; }
    public void setCienciaFiccion(boolean cienciaFiccion) { this.cienciaFiccion = cienciaFiccion; }
    public boolean isRomance() { return romance; }
    public void setRomance(boolean romance) { this.romance = romance; }
    public boolean isAnimacion() { return animacion; }
    public void setAnimacion(boolean animacion) { this.animacion = animacion; }
    public boolean isDocumental() { return documental; }
    public void setDocumental(boolean documental) { this.documental = documental; }
    public Integer getCalificacion() { return calificacion; }
    public void setCalificacion(Integer calificacion) { this.calificacion = calificacion; }
    public int getMinutosVistos() { return minutosVistos; }
    public void setMinutosVistos(int minutosVistos) { this.minutosVistos = minutosVistos; }
    public boolean isCompletada() { return completada; }
    public void setCompletada(boolean completada) { this.completada = completada; }
    public String getDispositivo() { return dispositivo; }
    public void setDispositivo(String dispositivo) { this.dispositivo = dispositivo; }
    public String getOrigenRecomendacion() { return origenRecomendacion; }
    public void setOrigenRecomendacion(String origenRecomendacion) { this.origenRecomendacion = origenRecomendacion; }
    public LocalDate getFechaVisualizacion() { return fechaVisualizacion; }
    public void setFechaVisualizacion(LocalDate fechaVisualizacion) { this.fechaVisualizacion = fechaVisualizacion; }

    @Override
    public String toString() {
        return "Usuario " + idUsuario + " (" + edad + ", " + pais + ") -> '" + titulo
                + "' calif=" + calificacion + " min=" + minutosVistos;
    }
}
