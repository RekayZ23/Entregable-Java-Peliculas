package com.streamflix.servicio;

import com.streamflix.dao.InteraccionDAO;
import com.streamflix.modelo.Interaccion;

import java.sql.SQLException;
import java.util.List;

/**
 * Guarda en memoria los datos leídos de Somee para no consultar la base
 * en cada visita a una página. Se renueva cada 10 minutos.
 */
public class Datos {

    private static final long VIGENCIA_MS = 10 * 60 * 1000L;
    private static List<Interaccion> cache;
    private static long cargadoEn = 0;

    private Datos() { }

    public static synchronized List<Interaccion> obtener() throws SQLException {
        long ahora = System.currentTimeMillis();
        if (cache == null || ahora - cargadoEn > VIGENCIA_MS) {
            cache = new InteraccionDAO().listarTodas();
            cargadoEn = ahora;
        }
        return cache;
    }

    /** Fuerza la lectura de nuevo desde la base de datos. */
    public static synchronized void refrescar() {
        cache = null;
    }
}
