package com.streamflix.servicio;

import com.streamflix.servicio.ArbolDecision.Atributo;
import com.streamflix.servicio.ArbolDecision.Ejemplo;
import weka.classifiers.Evaluation;
import weka.classifiers.trees.J48;
import weka.core.Attribute;
import weka.core.DenseInstance;
import weka.core.Instances;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Puente con Weka: convierte el conjunto de datos a formato ARFF / Instances y entrena J48.
 */
public class WekaJ48 {

    public static class Resultado {
        public String arbolTexto;
        public double exactitud;      // sobre el conjunto de prueba
        public int hojas, tamano;
    }

    private WekaJ48() { }

    public static Instances aInstancias(DatasetArbol ds, List<Ejemplo> lista) {
        ArrayList<Attribute> attrs = new ArrayList<>();
        for (Atributo a : ds.atributos) {
            if (a.nominal) attrs.add(new Attribute(a.nombre, new ArrayList<>(a.categorias)));
            else attrs.add(new Attribute(a.nombre));
        }
        attrs.add(new Attribute("gusta", new ArrayList<>(Arrays.asList("No", "Si"))));

        Instances ins = new Instances("streamflix_gusta", attrs, lista.size());
        ins.setClassIndex(attrs.size() - 1);
        for (Ejemplo e : lista) {
            double[] vals = Arrays.copyOf(e.x, e.x.length + 1);
            vals[vals.length - 1] = e.positivo ? 1 : 0;
            ins.add(new DenseInstance(1.0, vals));
        }
        return ins;
    }

    /** Todo el conjunto de datos en formato ARFF (texto), listo para abrir en Weka. */
    public static String arff(DatasetArbol ds) {
        return aInstancias(ds, ds.ejemplos).toString();
    }

    public static Resultado entrenar(DatasetArbol ds, List<Ejemplo> train, List<Ejemplo> test, int minHoja) throws Exception {
        Instances tr = aInstancias(ds, train), te = aInstancias(ds, test);
        J48 j48 = new J48();
        j48.setMinNumObj(minHoja);
        j48.buildClassifier(tr);

        Evaluation ev = new Evaluation(tr);
        ev.evaluateModel(j48, te);

        Resultado r = new Resultado();
        r.arbolTexto = j48.toString();
        r.exactitud = ev.pctCorrect();
        r.hojas = (int) j48.measureNumLeaves();
        r.tamano = (int) j48.measureTreeSize();
        return r;
    }

    /** Entrena J48 y devuelve {exactitud, precisión, sensibilidad, F1} (en %) de la clase "Si". */
    public static double[] evaluar(DatasetArbol ds, List<Ejemplo> train, List<Ejemplo> test, int minHoja) throws Exception {
        Instances tr = aInstancias(ds, train), te = aInstancias(ds, test);
        J48 j48 = new J48();
        j48.setMinNumObj(minHoja);
        j48.buildClassifier(tr);
        Evaluation ev = new Evaluation(tr);
        ev.evaluateModel(j48, te);
        return new double[] {
            ev.pctCorrect(), limpio(ev.precision(1)), limpio(ev.recall(1)), limpio(ev.fMeasure(1))
        };
    }

    private static double limpio(double v) {
        return Double.isNaN(v) ? 0 : 100.0 * v;
    }
}
