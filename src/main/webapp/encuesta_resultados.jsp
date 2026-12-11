<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="java.util.*, com.streamflix.dao.*, com.streamflix.servicio.*" %>
<%
  String error = null;
  List<EncuestaDAO.Respuesta> todas = null;
  ResumenEncuesta.Grupo a = null, b = null;
  try {
      todas = new EncuestaDAO().listar();
      a = ResumenEncuesta.resumir(todas, "Actual");
      b = ResumenEncuesta.resumir(todas, "Propuesto");
  } catch (Exception e) {
      error = e.getClass().getSimpleName() + ": " + e.getMessage();
  }
%>
<%!
  private String d(double v, int dec) { return String.format(Locale.US, "%." + dec + "f", v); }
%>
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>StreamFlix · Resultados de la encuesta</title>
  <link rel="stylesheet" href="<%= request.getContextPath() %>/css/estilo.css">
</head>
<body>
<jsp:include page="/includes/encabezado.jsp"><jsp:param name="activo" value="encuesta"/></jsp:include>

<main>
  <h1>Resultados de la encuesta</h1>
  <div class="sub">Comparación de la satisfacción con el sistema actual y con el sistema propuesto.
    &nbsp;·&nbsp; <a href="encuesta.jsp" style="color:#e50914">Responder la encuesta</a></div>

<% if (error != null) { %>
  <div class="error"><b>No se pudo leer la base de datos.</b><br><%= Html.esc(error) %></div>
<% } else if (a.n + b.n == 0) { %>
  <div class="error">Aún no hay respuestas. Llena la encuesta o ejecuta el script <code>streamflix_encuestas_demo.sql</code> en Somee para cargar respuestas de demostración.</div>
<% } else {
     ResumenEncuesta.Comparacion cSat = ResumenEncuesta.comparar(a.media[5], a.desv[5], a.n, b.media[5], b.desv[5], b.n);
     ResumenEncuesta.Comparacion cMin = ResumenEncuesta.comparar(a.minMedia, a.minDesv, a.nMin, b.minMedia, b.minDesv, b.nMin);
%>
  <div class="tarjetas">
    <div class="tarjeta"><div class="num"><%= a.n %> / <%= b.n %></div><div class="etq">Respuestas (actual / propuesto)</div></div>
    <div class="tarjeta"><div class="num"><%= d(a.csat, 0) %>% → <%= d(b.csat, 0) %>%</div><div class="etq">Satisfechos (4 o 5 en la P6)</div></div>
    <div class="tarjeta"><div class="num"><%= d(a.nps, 0) %> → <%= d(b.nps, 0) %></div><div class="etq">NPS (actual → propuesto)</div></div>
    <div class="tarjeta"><div class="num"><%= d(a.minMedia, 1) %> → <%= d(b.minMedia, 1) %></div><div class="etq">Minutos para elegir qué ver</div></div>
  </div>

  <h2>Puntuación media por pregunta (1 a 5)</h2>
  <p class="leyenda"><span><i style="background:#777"></i>Sistema actual</span><span><i style="background:#e50914"></i>Sistema propuesto</span></p>
  <div class="tabla-scroll">
    <table>
      <tr><th>Pregunta</th><th class="num">Actual</th><th class="num">Propuesto</th><th class="num">Diferencia</th><th class="num">p</th><th>Comparación</th></tr>
      <% for (int i = 0; i < 6; i++) {
           ResumenEncuesta.Comparacion c = ResumenEncuesta.comparar(a.media[i], a.desv[i], a.n, b.media[i], b.desv[i], b.n);
      %>
      <tr>
        <td><%= EncuestaDAO.ETIQUETAS[i] %></td>
        <td class="num"><%= d(a.media[i], 2) %> <span class="no">± <%= d(a.desv[i], 2) %></span></td>
        <td class="num"><%= d(b.media[i], 2) %> <span class="no">± <%= d(b.desv[i], 2) %></span></td>
        <td class="num"><%= String.format(Locale.US, "%+.2f", c.diferencia) %><%= c.significativa() ? " *" : "" %></td>
        <td class="num"><%= c.p < 0.001 ? "&lt; 0.001" : d(c.p, 3) %></td>
        <td class="celda-barra" style="min-width:230px">
          <span class="mini gris" style="width:<%= (int) Math.round(a.media[i] / 5.0 * 200) %>px"></span><br>
          <span class="mini" style="width:<%= (int) Math.round(b.media[i] / 5.0 * 200) %>px"></span>
        </td>
      </tr>
      <% } %>
    </table>
  </div>
  <p class="nota">* Diferencia estadísticamente significativa (prueba t de Welch, p &lt; 0.05).</p>

  <h2>Recomendación (NPS) y tiempo para decidir</h2>
  <div class="tabla-scroll">
    <table>
      <tr><th>Indicador</th><th class="num">Actual</th><th class="num">Propuesto</th></tr>
      <tr><td>Promotores (9–10)</td><td class="num"><%= d(a.promotores, 1) %>%</td><td class="num"><%= d(b.promotores, 1) %>%</td></tr>
      <tr><td>Pasivos (7–8)</td><td class="num"><%= d(a.pasivos, 1) %>%</td><td class="num"><%= d(b.pasivos, 1) %>%</td></tr>
      <tr><td>Detractores (0–6)</td><td class="num"><%= d(a.detractores, 1) %>%</td><td class="num"><%= d(b.detractores, 1) %>%</td></tr>
      <tr><td><b>NPS</b></td><td class="num"><b><%= d(a.nps, 0) %></b></td><td class="num"><b><%= d(b.nps, 0) %></b></td></tr>
      <tr><td>Minutos para elegir qué ver (media)</td>
          <td class="num"><%= d(a.minMedia, 1) %> <span class="no">(n=<%= a.nMin %>)</span></td>
          <td class="num"><%= d(b.minMedia, 1) %> <span class="no">(n=<%= b.nMin %>)</span></td></tr>
    </table>
  </div>
  <p class="nota">Diferencia en minutos (propuesto − actual): <b><%= String.format(Locale.US, "%+.1f", cMin.diferencia) %></b>,
    p <%= cMin.p < 0.001 ? "&lt; 0.001" : d(cMin.p, 3) %>. Diferencia en satisfacción general: <b><%= String.format(Locale.US, "%+.2f", cSat.diferencia) %></b>, p <%= cSat.p < 0.001 ? "&lt; 0.001" : d(cSat.p, 3) %>.</p>

  <h2>Comentarios recientes</h2>
  <%
    int mostrados = 0;
    for (int i = todas.size() - 1; i >= 0 && mostrados < 8; i--) {
        EncuestaDAO.Respuesta r = todas.get(i);
        if (r.comentario == null || r.comentario.trim().isEmpty()) continue;
        mostrados++;
  %>
    <div class="resumen-lista" style="margin-top:8px"><%= Html.esc(r.comentario) %></div>
  <% } %>
  <% if (mostrados == 0) { %><p class="nota">Todavía no hay comentarios escritos.</p><% } %>

  <details class="ayuda">
    <summary>¿Cómo se calculan los indicadores?</summary>
    <ul>
      <li><b>Escala Likert (1 a 5):</b> las seis primeras preguntas miden relevancia, descubrimiento, rapidez, variedad, confianza y satisfacción general.</li>
      <li><b>Satisfechos (CSAT):</b> porcentaje de usuarios que responden 4 o 5 en la satisfacción general.</li>
      <li><b>NPS:</b> porcentaje de promotores (9–10) menos porcentaje de detractores (0–6) en la pregunta de recomendación; va de −100 a +100.</li>
      <li><b>Prueba t de Welch:</b> compara las medias de los dos grupos sin suponer que tienen la misma varianza; el valor p es una aproximación con la distribución normal (adecuada con 30 o más respuestas por grupo).</li>
      <li><b>Diseño de la prueba:</b> cada usuario ve una sola versión del sistema (grupo A: actual, grupo B: propuesto) y responde la encuesta; así se evita que la comparación dependa de la memoria o de la opinión previa.</li>
    </ul>
  </details>
<% } %>
</main>

<jsp:include page="/includes/pie.jsp"/>
</body>
</html>
