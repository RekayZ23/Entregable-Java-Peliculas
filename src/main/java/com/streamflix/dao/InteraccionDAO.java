package com.streamflix.dao;

import com.streamflix.db.Conexion;
import com.streamflix.modelo.Interaccion;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a la tabla Interacciones. Lee los datos una sola vez para
 * trabajar luego en memoria con los algoritmos.
 */
public class InteraccionDAO {

    public int contar() throws SQLException {
        try (Connection con = Conexion.obtener();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM dbo.Interacciones")) {
            rs.next();
            return rs.getInt(1);
        }
    }

    public List<Interaccion> listarTodas() throws SQLException {
        String sql = "SELECT id_usuario, edad, pais, tipo_suscripcion, id_pelicula, titulo, anio, "
                + "duracion_min, director, es_accion, es_comedia, es_drama, es_terror, "
                + "es_ciencia_ficcion, es_romance, es_animacion, es_documental, calificacion, "
                + "minutos_vistos, completada, dispositivo, origen_recomendacion, fecha_visualizacion "
                + "FROM dbo.Interacciones";
        List<Interaccion> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        }
        return lista;
    }

    private Interaccion mapear(ResultSet rs) throws SQLException {
        Interaccion i = new Interaccion();
        i.setIdUsuario(rs.getInt("id_usuario"));
        i.setEdad(rs.getInt("edad"));
        i.setPais(rs.getString("pais"));
        i.setTipoSuscripcion(rs.getString("tipo_suscripcion"));
        i.setIdPelicula(rs.getInt("id_pelicula"));
        i.setTitulo(rs.getString("titulo"));
        i.setAnio(rs.getInt("anio"));
        i.setDuracionMin(rs.getInt("duracion_min"));
        i.setDirector(rs.getString("director"));
        i.setAccion(rs.getBoolean("es_accion"));
        i.setComedia(rs.getBoolean("es_comedia"));
        i.setDrama(rs.getBoolean("es_drama"));
        i.setTerror(rs.getBoolean("es_terror"));
        i.setCienciaFiccion(rs.getBoolean("es_ciencia_ficcion"));
        i.setRomance(rs.getBoolean("es_romance"));
        i.setAnimacion(rs.getBoolean("es_animacion"));
        i.setDocumental(rs.getBoolean("es_documental"));
        int cal = rs.getInt("calificacion");
        i.setCalificacion(rs.wasNull() ? null : cal);
        i.setMinutosVistos(rs.getInt("minutos_vistos"));
        i.setCompletada(rs.getBoolean("completada"));
        i.setDispositivo(rs.getString("dispositivo"));
        i.setOrigenRecomendacion(rs.getString("origen_recomendacion"));
        Date f = rs.getDate("fecha_visualizacion");
        i.setFechaVisualizacion(f == null ? null : f.toLocalDate());
        return i;
    }
}
