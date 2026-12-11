package com.streamflix.servicio;

import com.streamflix.dao.EncuestaDAO.Respuesta;

import java.util.List;

/**
 * Estadísticas de la encuesta por sistema (Actual / Propuesto) y comparación entre ambos.
 */
public class ResumenEncuesta {

    public static class Grupo {
        public String sistema;
        public int n, demo;
        public double[] media = new double[6];
        public double[] desv = new double[6];
        public double csat;              // % de respuestas 4 o 5 en la satisfacción general
        public double promotores, pasivos, detractores;   // % (NPS)
        public double nps;               // promotores - detractores
        public int nMin;
        public double minMedia, minDesv;
    }

    /** Diferencia Propuesto - Actual con prueba t de Welch (aproximación normal). */
    public static class Comparacion {
        public double diferencia;
        public double t;
        public double p;
        public boolean significativa() { return p < 0.05; }
    }

    private ResumenEncuesta() { }

    public static Grupo resumir(List<Respuesta> todas, String sistema) {
        Grupo g = new Grupo();
        g.sistema = sistema;
        double[] suma = new double[6], suma2 = new double[6];
        double sMin = 0, sMin2 = 0;
        int sat = 0, prom = 0, det = 0, pas = 0;
        for (Respuesta r : todas) {
            if (!sistema.equals(r.sistema)) continue;
            g.n++;
            if ("demo".equals(r.origen)) g.demo++;
            for (int i = 0; i < 6; i++) { suma[i] += r.p[i]; suma2[i] += (double) r.p[i] * r.p[i]; }
            if (r.p[5] >= 4) sat++;
            if (r.recomendaria >= 9) prom++; else if (r.recomendaria <= 6) det++; else pas++;
            if (r.minutosElegir != null) { g.nMin++; sMin += r.minutosElegir; sMin2 += (double) r.minutosElegir * r.minutosElegir; }
        }
        if (g.n > 0) {
            for (int i = 0; i < 6; i++) {
                g.media[i] = suma[i] / g.n;
                g.desv[i] = desviacion(suma[i], suma2[i], g.n);
            }
            g.csat = 100.0 * sat / g.n;
            g.promotores = 100.0 * prom / g.n;
            g.pasivos = 100.0 * pas / g.n;
            g.detractores = 100.0 * det / g.n;
            g.nps = g.promotores - g.detractores;
        }
        if (g.nMin > 0) {
            g.minMedia = sMin / g.nMin;
            g.minDesv = desviacion(sMin, sMin2, g.nMin);
        }
        return g;
    }

    private static double desviacion(double suma, double suma2, int n) {
        if (n < 2) return 0;
        double var = (suma2 - suma * suma / n) / (n - 1);
        return Math.sqrt(Math.max(0, var));
    }

    /** Compara dos medias (b - a) con la prueba t de Welch. */
    public static Comparacion comparar(double mediaA, double desvA, int nA, double mediaB, double desvB, int nB) {
        Comparacion c = new Comparacion();
        c.diferencia = mediaB - mediaA;
        if (nA < 2 || nB < 2) { c.p = 1; return c; }
        double se = Math.sqrt(desvA * desvA / nA + desvB * desvB / nB);
        if (se == 0) { c.t = 0; c.p = 1; return c; }
        c.t = c.diferencia / se;
        c.p = erfc(Math.abs(c.t) / Math.sqrt(2));
        return c;
    }

    /** Función de error complementaria (aproximación de Abramowitz y Stegun 7.1.26). */
    private static double erfc(double x) {
        double t = 1.0 / (1.0 + 0.3275911 * x);
        double y = 1 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t * Math.exp(-x * x);
        return 1 - y;
    }
}
