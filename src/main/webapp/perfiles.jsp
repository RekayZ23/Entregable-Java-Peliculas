<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="java.util.*, com.streamflix.modelo.*, com.streamflix.servicio.*" %>
<%
  String error = null;
  ModeloRecomendador m = null;
  Perfil sel = null;
  int uid = 1;
  int maxId = 1;
  try {
      m = ModeloRecomendador.obtener();
      maxId = Collections.max(m.perfiles.keySet());
      String ps = request.getParameter("usuario");
      if (ps != null && !ps.trim().isEmpty()) {
          try { uid = Integer.parseInt(ps.trim()); } catch (NumberFormatException ex) { uid = -1; }
      }
      sel = m.perfiles.get(uid);
  } catch (Exception e) {
      error = e.getClass().getSimpleName() + ": " + e.getMessage();
  }
%>
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>StreamFlix · Perfiles de usuario</title>
  <link rel="stylesheet" href="<%= request.getContextPath() %>/css/estilo.css">
</head>
<body>
<jsp:include page="/includes/encabezado.jsp"><jsp:param name="activo" value="perfiles"/></jsp:include>

<main>
  <h1>Perfiles de usuario</h1>
  <div class="sub">Preferencias de cada usuario y segmentos descubiertos automáticamente con k-means.</div>

<% if (error != null) { %>
  <div class="error"><b>No se pudo leer la base de datos.</b><br><%= Html.esc(error) %></div>
<% } else { %>

  <h2>Segmentos de usuarios (k-means, k = <%= m.k %>)</h2>
  <div class="tabla-scroll">
    <table class="mapa">
      <tr>
        <th>Segmento</th><th class="num">Usuarios</th><th class="num">Edad prom.</th>
        <% for (String g : Interaccion.NOMBRES_GENEROS) { %><th class="num"><%= g %></th><% } %>
      </tr>
      <% for (int s = 0; s < m.k; s++) {
           int mejor = 0;
           for (int g = 1; g < 8; g++) if (m.centroides[s][g] > m.centroides[s][mejor]) mejor = g;
      %>
      <tr>
        <td><%= Html.esc(m.nombreSegmento[s]) %></td>
        <td class="num"><%= m.tamano[s] %></td>
        <td class="num"><%= String.format(Locale.US, "%.1f", m.edadMedia[s]) %></td>
        <% for (int g = 0; g < 8; g++) {
             double pct = 100 * m.centroides[s][g];
             double alfa = Math.min(0.85, pct / 60.0);
        %>
        <td class="cel<%= g == mejor ? " max" : "" %>" style="background:rgba(229,9,20,<%= String.format(Locale.US, "%.2f", alfa) %>)"><%= String.format(Locale.US, "%.1f", pct) %>%</td>
        <% } %>
      </tr>
      <% } %>
    </table>
  </div>
  <p class="nota">Cada fila es el perfil promedio del segmento: qué porcentaje de su tiempo de visualización dedican a cada género.</p>

  <h2>Perfil individual</h2>
  <form class="form-linea" method="get" action="perfiles.jsp">
    <label>Usuario (1 a <%= maxId %>)
      <input type="number" name="usuario" min="1" max="<%= maxId %>" value="<%= uid > 0 ? uid : 1 %>">
    </label>
    <button type="submit">Ver perfil</button>
  </form>

  <% if (sel == null) { %>
    <div class="error">No existe un usuario con ese número. Prueba con un valor entre 1 y <%= maxId %>.</div>
  <% } else {
       double maxAf = 0;
       for (double v : sel.afinidad) if (v > maxAf) maxAf = v;
       // películas mejor puntuadas
       List<Map.Entry<Integer, Double>> favoritas = new ArrayList<>(sel.puntuaciones.entrySet());
       favoritas.sort((p, q) -> Double.compare(q.getValue(), p.getValue()));
  %>
    <div class="tarjetas">
      <div class="tarjeta"><div class="num">#<%= sel.id %></div><div class="etq">Usuario</div></div>
      <div class="tarjeta"><div class="num"><%= sel.edad %></div><div class="etq">Edad · <%= Html.esc(sel.pais) %></div></div>
      <div class="tarjeta"><div class="num"><%= Html.esc(sel.suscripcion) %></div><div class="etq">Suscripción</div></div>
      <div class="tarjeta"><div class="num"><%= sel.peliculasVistas %></div><div class="etq">Películas vistas</div></div>
      <div class="tarjeta"><div class="num"><%= String.format(Locale.US, "%.2f", sel.media) %> ★</div><div class="etq">Puntuación media</div></div>
    </div>
    <p class="nota">Segmento asignado: <b><%= sel.segmento >= 0 ? Html.esc(m.nombreSegmento[sel.segmento]) : "—" %></b></p>

    <div class="dos-col">
      <div>
        <h2>Afinidad por género</h2>
        <% for (int g = 0; g < 8; g++) {
             int w = maxAf == 0 ? 0 : (int) Math.round(100 * sel.afinidad[g] / maxAf);
        %>
        <div class="barra-genero">
          <div class="nombre"><%= Interaccion.NOMBRES_GENEROS[g] %></div>
          <div class="fondo"><div class="valor" style="width:<%= w %>%"></div></div>
          <div class="cant"><%= String.format(Locale.US, "%.0f", 100 * sel.afinidad[g]) %>%</div>
        </div>
        <% } %>
        <p class="nota">Porcentaje del tiempo visto en cada género.</p>
      </div>
      <div>
        <h2>Sus películas mejor puntuadas</h2>
        <div class="tabla-scroll">
          <table>
            <tr><th>Película</th><th>Géneros</th><th class="num">Puntuación</th></tr>
            <% int mostradas = 0;
               for (Map.Entry<Integer, Double> e : favoritas) {
                   if (mostradas++ == 6) break;
                   Interaccion c = m.catalogo.get(e.getKey());
            %>
            <tr>
              <td><%= Html.esc(c.getTitulo()) %></td>
              <td><%= Html.esc(c.generosTexto()) %></td>
              <td class="num"><%= String.format(Locale.US, "%.0f", e.getValue()) %> ★</td>
            </tr>
            <% } %>
          </table>
        </div>
      </div>
    </div>
  <% } %>

  <details class="ayuda">
    <summary>¿Cómo se construye el perfil?</summary>
    <ul>
      <li>La <b>afinidad</b> de un usuario por un género es la fracción de sus minutos vistos que corresponden a ese género.</li>
      <li>Si una película se abandonó antes del 40 %, no tiene calificación y se cuenta como puntuación 1 (señal implícita de rechazo).</li>
      <li><b>k-means</b> agrupa a los usuarios cuyos vectores de afinidad (8 géneros) son parecidos. Se usa inicialización k-means++ y 10 reinicios para evitar malos resultados.</li>
    </ul>
  </details>
<% } %>
</main>

<jsp:include page="/includes/pie.jsp"/>
</body>
</html>
