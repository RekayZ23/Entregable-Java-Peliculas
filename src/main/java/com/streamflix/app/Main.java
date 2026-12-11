package com.streamflix.app;

import com.streamflix.dao.InteraccionDAO;
import com.streamflix.modelo.Interaccion;

import java.util.List;

/**
 * Prueba de conexión: cuenta las filas y muestra las primeras 5.
 */
public class Main {

    public static void main(String[] args) {
        InteraccionDAO dao = new InteraccionDAO();
        try {
            System.out.println("Conectando a Somee...");
            System.out.println("Filas en Interacciones: " + dao.contar());

            List<Interaccion> datos = dao.listarTodas();
            System.out.println("Registros cargados en memoria: " + datos.size());
            datos.stream().limit(5).forEach(System.out::println);
        } catch (Exception e) {
            System.err.println("Error de conexión o lectura:");
            e.printStackTrace();
        }
    }
}
