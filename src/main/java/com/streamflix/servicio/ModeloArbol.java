package com.streamflix.servicio;

import com.streamflix.modelo.Interaccion;
import com.streamflix.modelo.Perfil;
import com.streamflix.servicio.ArbolDecision.Ejemplo;

import java.sql.SQLException;
import java.util.*;

/**
 * Entrena el árbol de decisión, lo evalúa con una partición 70 / 30 y recomienda películas.
 */
public class ModeloArbol {

    public static class Item {
        public int idPelicula;
        public String titulo;
        public int anio;
        public String generos;
        public double probabilidad;     // probabilidad de que le guste, según el árbol
    }

    public final DatasetArbol dataset;
    public final ArbolDecision arbol;
    public final List<Ejemplo> entrenamiento = new ArrayList<>();
    public final List<Ejemplo> prueba = new ArrayList<>();

    public double exactitud;       // sobre el conjunto de prueba
    public double lineaBase;       // acertar siempre la clase mayoritaria
    public int[][] confusion = new int[2][2];   // [real][predicho]  0 = No, 1 = Sí

    public ModeloArbol(DatasetArbol dataset, int maxProfundidad, int minHoja) {
        this.dataset = dataset;
        particionar(dataset.ejemplos, entrenamiento, prueba, 42L);
        arbol = new ArbolDecision(dataset.atributos, maxProfundidad, minHoja, 0.001);
        arbol.entrenar(entrenamiento);
        evaluar();
    }

    private ModeloArbol(DatasetArbol dataset, int maxProfundidad, int minHoja, boolean todo) {
        this.dataset = dataset;
        entrenamiento.addAll(dataset.ejemplos);
        arbol = new ArbolDecision(dataset.atributos, maxProfundidad, minHoja, 0.001);
        arbol.entrenar(entrenamiento);
    }

    /** Árbol entrenado con todos los ejemplos (sin partición); se usa en la validación cruzada. */
    public static ModeloArbol entrenadoConTodo(DatasetArbol ds, int maxProfundidad, int minHoja) {
        return new ModeloArbol(ds, maxProfundidad, minHoja, true);
    }

    /** Mezcla con semilla fija y separa 70 % entrenamiento / 30 % prueba. */
    public static void particionar(List<Ejemplo> todos, List<Ejemplo> train, List<Ejemplo> test, long semilla) {
        List<Ejemplo> copia = new ArrayList<>(todos);
        Collections.shuffle(copia, new Random(semilla));
        int corte = (int) Math.round(copia.size() * 0.7);
        train.addAll(copia.subList(0, corte));
        test.addAll(copia.subList(corte, copia.size()));
    }

    private void evaluar() {
        int bien = 0, positivos = 0;
        for (Ejemplo e : prueba) {
            boolean pred = arbol.probabilidad(e.x) >= 0.5;
            confusion[e.positivo ? 1 : 0][pred ? 1 : 0]++;
            if (pred == e.positivo) bien++;
            if (e.positivo) positivos++;
        }
        int n = prueba.size();
        exactitud = n == 0 ? 0 : 100.0 * bien / n;
        lineaBase = n == 0 ? 0 : 100.0 * Math.max(positivos, n - positivos) / n;
    }

    /** Películas no vistas ordenadas por la probabilidad de gustarle (desempata la puntuación global). */
    public List<Item> recomendar(Perfil u, int n) {
        List<Item> res = new ArrayList<>();
        for (Map.Entry<Integer, Interaccion> e : dataset.modelo.catalogo.entrySet()) {
            if (u.puntuaciones.containsKey(e.getKey())) continue;
            Item it = new Item();
            it.idPelicula = e.getKey();
            it.titulo = e.getValue().getTitulo();
            it.anio = e.getValue().getAnio();
            it.generos = e.getValue().generosTexto();
            it.probabilidad = arbol.probabilidad(dataset.vectorParaRecomendar(u, e.getValue()));
            res.add(it);
        }
        res.sort((a, b) -> {
            int c = Double.compare(b.probabilidad, a.probabilidad);
            if (c != 0) return c;
            return Double.compare(dataset.promedioPelicula.getOrDefault(b.idPelicula, 0.0),
                                  dataset.promedioPelicula.getOrDefault(a.idPelicula, 0.0));
        });
        return res.size() > n ? new ArrayList<>(res.subList(0, n)) : res;
    }

    // ---- caché para las páginas web ----
    private static DatasetArbol dsCache;
    private static String claveCache;
    private static ModeloArbol modeloCache;

    public static synchronized ModeloArbol obtener(int profundidad, int minHoja) throws SQLException {
        DatasetArbol ds = DatasetArbol.obtener();
        String clave = profundidad + "/" + minHoja;
        if (ds != dsCache || !clave.equals(claveCache)) {
            modeloCache = new ModeloArbol(ds, profundidad, minHoja);
            dsCache = ds;
            claveCache = clave;
        }
        return modeloCache;
    }
}
