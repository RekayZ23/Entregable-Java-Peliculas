package com.streamflix.dao;

import com.streamflix.db.Conexion;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Guarda y lee las respuestas de la encuesta de satisfacción (tabla dbo.Encuestas).
 * La tabla se crea sola la primera vez si no existe.
 */
public class EncuestaDAO {

    /** Preguntas tipo Likert (1 a 5), en el mismo orden que las columnas p1..p6. */
    public static final String[] PREGUNTAS = {
        "Las películas que me recomendó la plataforma coincidían con mis gustos.",
        "Descubrí películas que no conocía y que me gustaron.",
        "Encontré rápidamente algo para ver.",
        "Las recomendaciones fueron variadas, no repetitivas.",
        "Confío en las recomendaciones de la plataforma.",
        "En general, estoy satisfecho(a) con las recomendaciones que recibo."
    };

    public static final String[] ETIQUETAS = {
        "Relevancia", "Descubrimiento", "Rapidez", "Variedad", "Confianza", "Satisfacción general"
    };

    public static class Respuesta {
        public Integer idUsuario;
        public String sistema;               // "Actual" o "Propuesto"
        public int[] p = new int[6];         // 1 a 5
        public int recomendaria;             // 0 a 10
        public Integer minutosElegir;        // puede ser null
        public String comentario;
        public String origen = "real";
    }

    private static final String CREAR =
        "IF OBJECT_ID('dbo.Encuestas', 'U') IS NULL "
      + "CREATE TABLE dbo.Encuestas ("
      + " id INT IDENTITY(1,1) PRIMARY KEY,"
      + " fecha DATETIME NOT NULL DEFAULT GETDATE(),"
      + " id_usuario INT NULL,"
      + " sistema VARCHAR(20) NOT NULL CHECK (sistema IN ('Actual','Propuesto')),"
      + " p1_relevancia TINYINT NOT NULL CHECK (p1_relevancia BETWEEN 1 AND 5),"
      + " p2_descubrimiento TINYINT NOT NULL CHECK (p2_descubrimiento BETWEEN 1 AND 5),"
      + " p3_rapidez TINYINT NOT NULL CHECK (p3_rapidez BETWEEN 1 AND 5),"
      + " p4_variedad TINYINT NOT NULL CHECK (p4_variedad BETWEEN 1 AND 5),"
      + " p5_confianza TINYINT NOT NULL CHECK (p5_confianza BETWEEN 1 AND 5),"
      + " p6_satisfaccion TINYINT NOT NULL CHECK (p6_satisfaccion BETWEEN 1 AND 5),"
      + " p7_recomendaria TINYINT NOT NULL CHECK (p7_recomendaria BETWEEN 0 AND 10),"
      + " minutos_elegir INT NULL CHECK (minutos_elegir BETWEEN 0 AND 240),"
      + " comentario NVARCHAR(500) NULL,"
      + " origen VARCHAR(10) NOT NULL DEFAULT 'real')";

    public void asegurarTabla() throws SQLException {
        try (Connection con = Conexion.obtener(); Statement st = con.createStatement()) {
            st.execute(CREAR);
        }
    }

    public void guardar(Respuesta r) throws SQLException {
        asegurarTabla();
        String sql = "INSERT INTO dbo.Encuestas (id_usuario, sistema, p1_relevancia, p2_descubrimiento, p3_rapidez, "
                + "p4_variedad, p5_confianza, p6_satisfaccion, p7_recomendaria, minutos_elegir, comentario, origen) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection con = Conexion.obtener(); PreparedStatement ps = con.prepareStatement(sql)) {
            if (r.idUsuario == null) ps.setNull(1, Types.INTEGER); else ps.setInt(1, r.idUsuario);
            ps.setString(2, r.sistema);
            for (int i = 0; i < 6; i++) ps.setInt(3 + i, r.p[i]);
            ps.setInt(9, r.recomendaria);
            if (r.minutosElegir == null) ps.setNull(10, Types.INTEGER); else ps.setInt(10, r.minutosElegir);
            if (r.comentario == null || r.comentario.isEmpty()) ps.setNull(11, Types.NVARCHAR);
            else ps.setString(11, r.comentario);
            ps.setString(12, r.origen);
            ps.executeUpdate();
        }
    }

    public List<Respuesta> listar() throws SQLException {
        asegurarTabla();
        List<Respuesta> lista = new ArrayList<>();
        String sql = "SELECT id_usuario, sistema, p1_relevancia, p2_descubrimiento, p3_rapidez, p4_variedad, "
                + "p5_confianza, p6_satisfaccion, p7_recomendaria, minutos_elegir, comentario, origen "
                + "FROM dbo.Encuestas ORDER BY id";
        try (Connection con = Conexion.obtener(); Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Respuesta r = new Respuesta();
                int u = rs.getInt(1);
                r.idUsuario = rs.wasNull() ? null : u;
                r.sistema = rs.getString(2);
                for (int i = 0; i < 6; i++) r.p[i] = rs.getInt(3 + i);
                r.recomendaria = rs.getInt(9);
                int m = rs.getInt(10);
                r.minutosElegir = rs.wasNull() ? null : m;
                r.comentario = rs.getString(11);
                r.origen = rs.getString(12);
                lista.add(r);
            }
        }
        return lista;
    }
}
