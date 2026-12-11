package com.streamflix.servicio;

import java.util.*;

/**
 * Árbol de decisión estilo C4.5 implementado desde cero, con clase binaria
 * (le gusta / no le gusta la película).
 *
 *  - Atributos numéricos: división binaria "<= umbral" / "> umbral".
 *  - Atributos nominales: una rama por categoría.
 *  - Criterio: razón de ganancia de información (entre las divisiones con ganancia
 *    mayor o igual al promedio), con poda previa (profundidad máxima, tamaño mínimo
 *    de hoja y ganancia mínima).
 *
 * La construcción, la clasificación, el conteo, la extracción de reglas y el dibujo
 * del árbol son funciones RECURSIVAS.
 */
public class ArbolDecision {

    // ------------------------------------------------------------------ estructuras
    public static class Atributo {
        public final String nombre;
        public final boolean nominal;
        public final List<String> categorias;
        public Atributo(String nombre, boolean nominal, List<String> categorias) {
            this.nombre = nombre; this.nominal = nominal; this.categorias = categorias;
        }
    }

    public static class Ejemplo {
        public final double[] x;          // valor numérico, o índice de categoría si es nominal
        public final boolean positivo;
        public Ejemplo(double[] x, boolean positivo) { this.x = x; this.positivo = positivo; }
    }

    public static class Nodo {
        public boolean hoja = true;
        public int n, positivos;
        public int atributo = -1;
        public boolean nominal;
        public double umbral;
        public List<Nodo> hijos = new ArrayList<>();
        public List<String> etiquetas = new ArrayList<>();
        public List<Integer> categoriaHijo = new ArrayList<>();   // solo nominales

        /** Probabilidad de "le gusta" con suavizado de Laplace. */
        public double probPositivo() { return (positivos + 1.0) / (n + 2.0); }
    }

    public static class Regla {
        public String condicion;
        public int n, positivos;
        public double prob;
        public boolean gusta;
    }

    private static class Division {
        int atributo; double umbral; boolean nominal; double ganancia, razon;
    }

    // ------------------------------------------------------------------ parámetros
    private final List<Atributo> atributos;
    private final int maxProfundidad;
    private final int minHoja;
    private final double minGanancia;
    public Nodo raiz;

    public ArbolDecision(List<Atributo> atributos, int maxProfundidad, int minHoja, double minGanancia) {
        this.atributos = atributos;
        this.maxProfundidad = maxProfundidad;
        this.minHoja = minHoja;
        this.minGanancia = minGanancia;
    }

    public List<Atributo> getAtributos() { return atributos; }

    public void entrenar(List<Ejemplo> datos) {
        raiz = construir(datos, 0, new boolean[atributos.size()]);
    }

    // ================================================================ CONSTRUCCIÓN (recursiva)
    private Nodo construir(List<Ejemplo> datos, int prof, boolean[] usados) {
        Nodo nodo = new Nodo();
        nodo.n = datos.size();
        nodo.positivos = contarPositivos(datos);

        boolean puro = nodo.positivos == 0 || nodo.positivos == nodo.n;
        if (puro || prof >= maxProfundidad || nodo.n < 2 * minHoja) return nodo;   // caso base

        Division d = mejorDivision(datos, usados);
        if (d == null || d.ganancia < minGanancia) return nodo;                    // caso base

        nodo.hoja = false;
        nodo.atributo = d.atributo;
        nodo.nominal = d.nominal;
        nodo.umbral = d.umbral;
        Atributo at = atributos.get(d.atributo);

        if (d.nominal) {
            boolean[] usados2 = usados.clone();
            usados2[d.atributo] = true;
            for (int c = 0; c < at.categorias.size(); c++) {
                List<Ejemplo> parte = new ArrayList<>();
                for (Ejemplo e : datos) if ((int) e.x[d.atributo] == c) parte.add(e);
                if (parte.isEmpty()) continue;
                nodo.categoriaHijo.add(c);
                nodo.etiquetas.add("= " + at.categorias.get(c));
                nodo.hijos.add(construir(parte, prof + 1, usados2));              // llamada recursiva
            }
        } else {
            List<Ejemplo> izq = new ArrayList<>(), der = new ArrayList<>();
            for (Ejemplo e : datos) (e.x[d.atributo] <= d.umbral ? izq : der).add(e);
            if (at.nombre.startsWith("g_") && d.umbral == 0.5) {
                String g = at.nombre.substring(2);
                nodo.etiquetas.add("no es " + g);
                nodo.etiquetas.add("es " + g);
            } else {
                nodo.etiquetas.add("≤ " + formato(d.umbral));
                nodo.etiquetas.add("> " + formato(d.umbral));
            }
            nodo.hijos.add(construir(izq, prof + 1, usados));                     // llamada recursiva
            nodo.hijos.add(construir(der, prof + 1, usados));                     // llamada recursiva
        }
        return nodo;
    }

    private Division mejorDivision(List<Ejemplo> datos, boolean[] usados) {
        int n = datos.size();
        double hPadre = entropia(contarPositivos(datos), n);
        List<Division> candidatas = new ArrayList<>();
        for (int a = 0; a < atributos.size(); a++) {
            Division d;
            if (atributos.get(a).nominal) d = usados[a] ? null : divisionNominal(datos, a, hPadre);
            else d = divisionNumerica(datos, a, hPadre);
            if (d != null && d.ganancia > 1e-9) candidatas.add(d);
        }
        if (candidatas.isEmpty()) return null;
        double media = 0;
        for (Division d : candidatas) media += d.ganancia;
        media /= candidatas.size();
        Division mejor = null;
        for (Division d : candidatas) {
            if (d.ganancia >= media - 1e-12 && (mejor == null || d.razon > mejor.razon)) mejor = d;
        }
        return mejor;
    }

    private Division divisionNumerica(List<Ejemplo> datos, int a, double hPadre) {
        List<Ejemplo> orden = new ArrayList<>(datos);
        orden.sort(Comparator.comparingDouble(e -> e.x[a]));
        int n = orden.size(), posTotal = contarPositivos(orden), posIzq = 0;
        Division mejor = null;
        for (int i = 0; i < n - 1; i++) {
            if (orden.get(i).positivo) posIzq++;
            double v = orden.get(i).x[a], w = orden.get(i + 1).x[a];
            if (v == w) continue;
            int nl = i + 1, nr = n - nl;
            if (nl < minHoja || nr < minHoja) continue;
            double gan = hPadre - (nl * entropia(posIzq, nl) + nr * entropia(posTotal - posIzq, nr)) / n;
            if (mejor == null || gan > mejor.ganancia) {
                Division d = new Division();
                d.atributo = a; d.nominal = false; d.umbral = (v + w) / 2.0; d.ganancia = gan;
                double p = (double) nl / n;
                double info = entropia2(p);
                d.razon = info > 0 ? gan / info : 0;
                mejor = d;
            }
        }
        return mejor;
    }

    private Division divisionNominal(List<Ejemplo> datos, int a, double hPadre) {
        int k = atributos.get(a).categorias.size(), n = datos.size();
        int[] tam = new int[k], pos = new int[k];
        for (Ejemplo e : datos) {
            int c = (int) e.x[a];
            tam[c]++;
            if (e.positivo) pos[c]++;
        }
        int noVacias = 0;
        double hHijos = 0, info = 0;
        for (int c = 0; c < k; c++) {
            if (tam[c] == 0) continue;
            if (tam[c] < minHoja) return null;
            noVacias++;
            double p = (double) tam[c] / n;
            hHijos += p * entropia(pos[c], tam[c]);
            info -= p * Math.log(p) / Math.log(2);
        }
        if (noVacias < 2) return null;
        Division d = new Division();
        d.atributo = a; d.nominal = true; d.ganancia = hPadre - hHijos;
        d.razon = info > 0 ? d.ganancia / info : 0;
        return d;
    }

    // ================================================================ CLASIFICACIÓN (recursiva)
    public double probabilidad(double[] x) { return probabilidad(raiz, x); }

    private static double probabilidad(Nodo nd, double[] x) {
        if (nd.hoja) return nd.probPositivo();                                    // caso base
        if (nd.nominal) {
            int c = (int) x[nd.atributo];
            for (int i = 0; i < nd.hijos.size(); i++) {
                if (nd.categoriaHijo.get(i) == c) return probabilidad(nd.hijos.get(i), x);
            }
            return nd.probPositivo();                                             // categoría no vista
        }
        return probabilidad(x[nd.atributo] <= nd.umbral ? nd.hijos.get(0) : nd.hijos.get(1), x);
    }

    // ================================================================ FUNCIONES RECURSIVAS SOBRE LA ESTRUCTURA
    public static int contarNodos(Nodo nd) {
        int total = 1;
        for (Nodo h : nd.hijos) total += contarNodos(h);
        return total;
    }

    public static int contarHojas(Nodo nd) {
        if (nd.hoja) return 1;
        int total = 0;
        for (Nodo h : nd.hijos) total += contarHojas(h);
        return total;
    }

    public static int profundidad(Nodo nd) {
        if (nd.hoja) return 0;
        int max = 0;
        for (Nodo h : nd.hijos) max = Math.max(max, profundidad(h));
        return 1 + max;
    }

    /** Condición de una rama, para armar las reglas. */
    private static class Cond {
        final String atributo; final int tipo; final double valor; final String texto;
        // tipo 0: atributo <= valor | tipo 1: atributo > valor | tipo 2: texto tal cual
        Cond(String atributo, int tipo, double valor, String texto) {
            this.atributo = atributo; this.tipo = tipo; this.valor = valor; this.texto = texto;
        }
    }

    /** Recorre el árbol acumulando las condiciones y produce una regla por cada hoja. */
    public static void reglas(Nodo nd, List<Atributo> atributos, List<Regla> salida) {
        reglas(nd, atributos, new ArrayList<>(), salida);
    }

    private static void reglas(Nodo nd, List<Atributo> atributos, List<Cond> camino, List<Regla> salida) {
        if (nd.hoja) {                                                            // caso base
            Regla r = new Regla();
            r.condicion = camino.isEmpty() ? "(sin condiciones)" : resumir(camino);
            r.n = nd.n; r.positivos = nd.positivos; r.prob = nd.probPositivo(); r.gusta = r.prob >= 0.5;
            salida.add(r);
            return;
        }
        Atributo at = atributos.get(nd.atributo);
        for (int i = 0; i < nd.hijos.size(); i++) {
            List<Cond> nuevo = new ArrayList<>(camino);
            String et = nd.etiquetas.get(i);
            if (at.nominal) {
                nuevo.add(new Cond(at.nombre, 2, 0, at.nombre + " " + et));
            } else if (at.nombre.startsWith("g_") && nd.umbral == 0.5) {
                nuevo.add(new Cond(at.nombre, 2, 0, "la película " + et));
            } else {
                nuevo.add(new Cond(at.nombre, i == 0 ? 0 : 1, nd.umbral, null));
            }
            reglas(nd.hijos.get(i), atributos, nuevo, salida);                    // llamada recursiva
        }
    }

    /** Junta las condiciones repetidas sobre una misma variable: "0.1 < x ≤ 0.2". */
    private static String resumir(List<Cond> camino) {
        LinkedHashMap<String, double[]> limites = new LinkedHashMap<>();   // {inferior, superior}
        List<String> textos = new ArrayList<>();
        List<String> orden = new ArrayList<>();
        for (Cond c : camino) {
            if (c.tipo == 2) { textos.add(c.texto); orden.add("T" + (textos.size() - 1)); continue; }
            double[] l = limites.get(c.atributo);
            if (l == null) {
                l = new double[] {Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY};
                limites.put(c.atributo, l);
                orden.add("N" + c.atributo);
            }
            if (c.tipo == 0) l[1] = Math.min(l[1], c.valor); else l[0] = Math.max(l[0], c.valor);
        }
        List<String> partes = new ArrayList<>();
        for (String o : orden) {
            if (o.charAt(0) == 'T') { partes.add(textos.get(Integer.parseInt(o.substring(1)))); continue; }
            String nombre = o.substring(1);
            double[] l = limites.get(nombre);
            boolean inf = l[0] != Double.NEGATIVE_INFINITY, sup = l[1] != Double.POSITIVE_INFINITY;
            if (inf && sup) partes.add(formato(l[0]) + " < " + nombre + " ≤ " + formato(l[1]));
            else if (sup)   partes.add(nombre + " ≤ " + formato(l[1]));
            else            partes.add(nombre + " > " + formato(l[0]));
        }
        return String.join(" Y ", partes);
    }

    /** Dibuja el árbol como HTML anidado. */
    public static String aHtml(Nodo nd, List<Atributo> atributos) {
        StringBuilder sb = new StringBuilder();
        if (nd.hoja) {
            double p = nd.probPositivo();
            sb.append("<span class='hoja ").append(p >= 0.5 ? "si" : "no").append("'>")
              .append(p >= 0.5 ? "Le gusta" : "No le gusta").append(" · ")
              .append(Math.round(p * 100)).append("% · n=").append(nd.n).append("</span>");
            return sb.toString();
        }
        sb.append("<span class='pregunta'>¿")
          .append(Html.esc(atributos.get(nd.atributo).nombre)).append("?</span>")
          .append(" <small class='no'>n=").append(nd.n).append("</small><ul>");
        for (int i = 0; i < nd.hijos.size(); i++) {
            sb.append("<li><span class='rama'>").append(Html.esc(nd.etiquetas.get(i))).append("</span>")
              .append(aHtml(nd.hijos.get(i), atributos))                          // llamada recursiva
              .append("</li>");
        }
        sb.append("</ul>");
        return sb.toString();
    }

    // ------------------------------------------------------------------ utilidades
    private static int contarPositivos(List<Ejemplo> datos) {
        int c = 0;
        for (Ejemplo e : datos) if (e.positivo) c++;
        return c;
    }

    private static double entropia(int pos, int n) {
        if (n == 0 || pos == 0 || pos == n) return 0;
        return entropia2((double) pos / n);
    }

    private static double entropia2(double p) {
        if (p <= 0 || p >= 1) return 0;
        return -(p * Math.log(p) + (1 - p) * Math.log(1 - p)) / Math.log(2);
    }

    private static String formato(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-9) return String.valueOf((long) Math.rint(v));
        return String.format(Locale.US, "%.3f", v);
    }
}
