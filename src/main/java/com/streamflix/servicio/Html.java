package com.streamflix.servicio;

/** Escapa texto para mostrarlo de forma segura en HTML. */
public class Html {
    private Html() { }

    public static String esc(Object o) {
        if (o == null) return "";
        return o.toString()
                .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
