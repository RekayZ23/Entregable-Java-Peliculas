<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="java.util.*, com.streamflix.modelo.*, com.streamflix.servicio.*" %>
<%
  String error = null;
  List<Patrones.FilaGenero> generos = null;
  List<Patrones.FilaGrupo> porEdad = null, porPais = null;
  List<Patrones.FilaSimple> porDisp = null, porSusc = null;
  List<Patrones.Correlacion> corrs = null;
  List<String> hallazgos = null;
  try {
      List<Interaccion> datos = Datos.obtener();
      generos   = Patrones.porGenero(datos);
      porEdad   = Patrones.generoPorEdad(datos);
      porPais   = Patrones.generoPorPais(datos);
      porDisp   = Patrones.porDispositivo(datos);
      porSusc   = Patrones.porSuscripcion(datos);
      corrs     = Patrones.correlaciones(datos);
      hallazgos = Patrones.hallazgos(datos);
  } catch (Exception e) {
      error = e.getClass().getSimpleName() + ": " + e.getMessage();
  }
%>
<%!
  // Dibuja una tabla "mapa de calor": género (columnas) por grupo (filas)
  private String mapaCalor(List<Patrones.FilaGrupo> filas, String titulo) {
      StringBuilder sb = new StringBuilder();
      sb.append("<div class='tabla-scroll'><table class='mapa'><tr><th>").append(titulo).append("</th>");
      for (String g : Interaccion.NOMBRES_GENEROS) sb.append("<th class='num'>").append(g).append("</th>");
      sb.append("<th class='num'>Registros</th></tr>");
      for (Patrones.FilaGrupo f : filas) {
          int mejor = 0;
          for (int g = 1; g < 8; g++) if (f.pct(g) > f.pct(mejor)) mejor = g;
          sb.append("<tr><td>").append(Html.esc(f.grupo)).append("</td>");
          for (int g = 0; g < 8; g++) {
              double alfa = Math.min(0.85, f.pct(g) / 60.0);
              sb.append("<td class='cel").append(g == mejor && f.total > 0 ? " max" : "")
                .append("' style='background:rgba(229,9,20,").append(String.format(Locale.US, "%.2f", alfa)).append(")'>")
                .append(String.format(Locale.US, "%.1f", f.pct(g))).append("%</td>");
          }
          sb.append("<td class='num'>").append(f.total).append("</td></tr>");
      }
      sb.append("</table></div>");
      return sb.toString();
  }

  private String tablaSimple(List<Patrones.FilaSimple> filas, String titulo) {
      StringBuilder sb = new StringBuilder();
      sb.append("<div class='tabla-scroll'><table><tr><th>").append(titulo)
        .append("</th><th class='num'>Registros</th><th class='num'>Min. vistos (prom.)</th>")
        .append("<th class='num'>% visto (prom.)</th><th class='num'>% completadas</th>")
        .append("<th class='num'>Calificación prom.</th></tr>");
      for (Patrones.FilaSimple f : filas) {
          sb.append("<tr><td>").append(Html.esc(f.etiqueta)).append("</td>")
            .append("<td class='num'>").append(f.n).append("</td>")
            .append("<td class='num'>").append(String.format(Locale.US, "%.1f", f.minutosPromedio)).append("</td>")
            .append("<td class='num'>").append(String.format(Locale.US, "%.1f", f.pctVisto)).append("%</td>")
            .append("<td class='num'>").append(String.format(Locale.US, "%.1f", f.pctCompletadas)).append("%</td>")
            .append("<td class='num'>").append(String.format(Locale.US, "%.2f", f.calificacionPromedio)).append(" ★</td></tr>");
      }
      sb.append("</table></div>");
      return sb.toString();
  }
%>
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>StreamFlix · Patrones y correlaciones</title>
  <link rel="stylesheet" href="<%= request.getContextPath() %>/css/estilo.css">
</head>
<body>
<jsp:include page="/includes/encabezado.jsp"><jsp:param name="activo" value="patrones"/></jsp:include>

<main>
  <h1>Patrones y correlaciones</h1>
  <div class="sub">Análisis del comportamiento de los usuarios a partir del historial de visualización.</div>

<% if (error != null) { %>
  <div class="error"><b>No se pudo leer la base de datos.</b><br><%= Html.esc(error) %></div>
<% } else { %>

  <h2>Hallazgos principales</h2>
  <ul class="hallazgos">
    <% for (String h : hallazgos) { %><li><%= Html.esc(h) %></li><% } %>
  </ul>

  <h2>1. Rendimiento por género</h2>
  <div class="tabla-scroll">
    <table>
      <tr><th>Género</th><th class="num">Visualizaciones</th><th class="num">Calificadas</th>
          <th>Calificación promedio</th><th class="num">% completadas</th></tr>
      <% for (Patrones.FilaGenero f : generos) { %>
      <tr>
        <td><%= f.genero %></td>
        <td class="num"><%= f.vistas %></td>
        <td class="num"><%= f.calificadas %></td>
        <td class="celda-barra">
          <span class="mini" style="width:<%= (int) Math.round(f.promedio / 5.0 * 100) %>px"></span><%= String.format(Locale.US, "%.2f", f.promedio) %> ★
        </td>
        <td class="num"><%= String.format(Locale.US, "%.1f", f.pctCompletadas) %>%</td>
      </tr>
      <% } %>
    </table>
  </div>
  <p class="nota">Una película con varios géneros cuenta en cada uno de ellos.</p>

  <h2>2. Correlaciones (coeficiente de Pearson)</h2>
  <div class="tabla-scroll">
    <table>
      <tr><th>Variables</th><th class="num">r</th><th class="num">Registros</th><th>Fuerza de la relación</th></tr>
      <% for (Patrones.Correlacion c : corrs) {
           double a = Math.abs(c.r);
           String clase = a >= 0.5 ? "f-fuerte" : a >= 0.3 ? "f-moderada" : a >= 0.1 ? "f-debil" : "";
      %>
      <tr>
        <td><%= Html.esc(c.variables) %></td>
        <td class="num"><%= String.format(Locale.US, "%.3f", c.r) %></td>
        <td class="num"><%= c.n %></td>
        <td><span class="etiqueta-fuerza <%= clase %>"><%= c.fuerza() %></span></td>
      </tr>
      <% } %>
    </table>
  </div>
  <p class="nota">r va de −1 a +1. Cerca de 0 no hay relación lineal; cerca de ±1 la relación es muy fuerte.</p>

  <h2>3. Género preferido por grupo de edad</h2>
  <%= mapaCalor(porEdad, "Grupo de edad") %>
  <p class="nota">Cada celda es el % de visualizaciones del grupo que incluyen ese género. El recuadro marca el género dominante de cada fila.</p>

  <h2>4. Género preferido por país</h2>
  <%= mapaCalor(porPais, "País") %>

  <h2>5. Comportamiento por dispositivo</h2>
  <%= tablaSimple(porDisp, "Dispositivo") %>

  <h2>6. Comportamiento por tipo de suscripción</h2>
  <%= tablaSimple(porSusc, "Suscripción") %>
<% } %>
</main>

<jsp:include page="/includes/pie.jsp"/>
</body>
</html>
