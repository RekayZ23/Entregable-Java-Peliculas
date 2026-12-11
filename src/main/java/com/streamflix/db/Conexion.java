package com.streamflix.db;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Crea conexiones a la base de datos de Somee (SQL Server).
 *
 * Las credenciales se leen, en este orden, de:
 *   1) variables de entorno: DB_SERVIDOR, DB_NOMBRE, DB_USUARIO, DB_PASSWORD  (despliegue en la nube)
 *   2) el archivo db.properties del classpath                                  (desarrollo local)
 */
public class Conexion {

    private static final Properties PROPS = new Properties();

    static {
        try (InputStream in = Conexion.class.getResourceAsStream("/db.properties")) {
            if (in != null) PROPS.load(in);
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private Conexion() { }

    private static String valor(String variableEntorno, String clavePropiedad) {
        String e = System.getenv(variableEntorno);
        if (e != null && !e.trim().isEmpty()) return e.trim();
        return PROPS.getProperty(clavePropiedad);
    }

    public static Connection obtener() throws SQLException {
        String servidor = valor("DB_SERVIDOR", "db.servidor");
        String nombre = valor("DB_NOMBRE", "db.nombre");
        String usuario = valor("DB_USUARIO", "db.usuario");
        String password = valor("DB_PASSWORD", "db.password");
        if (servidor == null || nombre == null || usuario == null || password == null) {
            throw new SQLException("Faltan las credenciales de la base de datos. Define las variables de entorno "
                    + "DB_SERVIDOR, DB_NOMBRE, DB_USUARIO y DB_PASSWORD, o crea el archivo db.properties "
                    + "(ver db.properties.example).");
        }
        try {
            Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("No se encontró el driver de SQL Server", e);
        }
        String url = "jdbc:sqlserver://" + servidor + ":1433;"
                + "databaseName=" + nombre + ";"
                + "encrypt=true;trustServerCertificate=true;loginTimeout=30;";
        return DriverManager.getConnection(url, usuario, password);
    }
}
