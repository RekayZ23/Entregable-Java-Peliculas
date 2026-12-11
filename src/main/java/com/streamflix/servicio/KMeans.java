package com.streamflix.servicio;

import java.util.Arrays;
import java.util.Random;

/**
 * Agrupamiento k-means con inicialización k-means++ y varios reinicios.
 */
public class KMeans {

    public static class Resultado {
        public int[] asignacion;
        public double[][] centroides;
        public double inercia;
    }

    private KMeans() { }

    public static Resultado ejecutar(double[][] x, int k, int maxIter, int reinicios, long semilla) {
        k = Math.min(k, x.length);
        Random rnd = new Random(semilla);
        Resultado mejor = null;
        for (int r = 0; r < reinicios; r++) {
            Resultado res = una(x, k, maxIter, rnd);
            if (mejor == null || res.inercia < mejor.inercia) mejor = res;
        }
        return mejor;
    }

    private static Resultado una(double[][] x, int k, int maxIter, Random rnd) {
        int n = x.length, d = x[0].length;
        double[][] c = inicializar(x, k, rnd);
        int[] asig = new int[n];
        Arrays.fill(asig, -1);

        for (int it = 0; it < maxIter; it++) {
            boolean cambio = false;
            for (int i = 0; i < n; i++) {
                int m = masCercano(x[i], c);
                if (m != asig[i]) { asig[i] = m; cambio = true; }
            }
            if (!cambio) break;

            double[][] suma = new double[k][d];
            int[] cnt = new int[k];
            for (int i = 0; i < n; i++) {
                cnt[asig[i]]++;
                for (int j = 0; j < d; j++) suma[asig[i]][j] += x[i][j];
            }
            for (int q = 0; q < k; q++) {
                if (cnt[q] == 0) {
                    c[q] = x[rnd.nextInt(n)].clone();
                } else {
                    for (int j = 0; j < d; j++) c[q][j] = suma[q][j] / cnt[q];
                }
            }
        }
        Resultado res = new Resultado();
        res.asignacion = asig;
        res.centroides = c;
        for (int i = 0; i < n; i++) res.inercia += dist2(x[i], c[asig[i]]);
        return res;
    }

    private static double[][] inicializar(double[][] x, int k, Random rnd) {
        int n = x.length;
        double[][] c = new double[k][];
        c[0] = x[rnd.nextInt(n)].clone();
        double[] d2 = new double[n];
        for (int q = 1; q < k; q++) {
            double total = 0;
            for (int i = 0; i < n; i++) {
                double mejor = Double.MAX_VALUE;
                for (int p = 0; p < q; p++) mejor = Math.min(mejor, dist2(x[i], c[p]));
                d2[i] = mejor;
                total += mejor;
            }
            double objetivo = rnd.nextDouble() * total, acum = 0;
            int elegido = n - 1;
            for (int i = 0; i < n; i++) {
                acum += d2[i];
                if (acum >= objetivo) { elegido = i; break; }
            }
            c[q] = x[elegido].clone();
        }
        return c;
    }

    private static int masCercano(double[] p, double[][] c) {
        int mejor = 0;
        double dm = Double.MAX_VALUE;
        for (int q = 0; q < c.length; q++) {
            double d = dist2(p, c[q]);
            if (d < dm) { dm = d; mejor = q; }
        }
        return mejor;
    }

    private static double dist2(double[] a, double[] b) {
        double s = 0;
        for (int j = 0; j < a.length; j++) s += (a[j] - b[j]) * (a[j] - b[j]);
        return s;
    }
}
