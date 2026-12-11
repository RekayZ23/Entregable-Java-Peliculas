<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="java.util.*, com.streamflix.modelo.*, com.streamflix.servicio.*" %>
<%
  String error = null;
  ModeloRecomendador m = null;
  Perfil sel = null;
  int uid = 1, k = 30, maxId = 1;
  List<FiltradoColaborativo.Vecino> vecinos = null;
  List<FiltradoColaborativo.Recomendacion> recs = null;
  List<RankingGeneral.Fila> actual = null;
  try {
      m = ModeloRecomendador.obtener();
      maxId = Collections.max(m.perfiles.keySet());
      try { uid = Integer.parseInt(request.getParameter("usuario").trim()); } catch (Exception ex) { uid = 1; }
      try { k = Integer.parseInt(request.getParameter("k").trim()); } catch (Exception ex) { k = 30; }
      k = Math.max(5, Math.min(100, k));
      sel = m.perfiles.get(uid);
      if (sel != null) {
          FiltradoColaborativo fc = new FiltradoColaborativo(m);
          vecinos = fc.vecinos(sel, k);
          recs = fc.recomendar(sel, k, 10, 2);
          actual = new RankingGeneral(m).top(sel, 10);
      }
  } catch (Exception e) {
      error = e.getClass().getSimpleName() + ": " + e.getMessage();
  }
%>
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>StreamFlix · Recomendaciones</title>
  <link rel="stylesheet" href="<%= request.getContextPath() %>/css/estilo.css">
</head>
<body>
<jsp:include page="/includes/encabezado.jsp"><jsp:param name="activo" value="recomendaciones"/></jsp:include>

<main>
  <h1>Recomendaciones</h1>
  <div class="sub">Filtrado colaborativo: se recomienda lo que les gustó a los usuarios más parecidos.</div>

<% if (error != null) { %>
  <div class="error"><b>No se pudo leer la base de datos.</b><br><%= Html.esc(error) %></div>
<% } else { %>

  <form class="form-linea" method="get" action="recomendaciones.jsp">
    <label>Usuario (1 a <%= maxId %>)
      <input type="number" name="usuario" min="1" max="<%= maxId %>" value="<%= uid %>">
    </label>
    <label>Vecinos (k)
      <input type="number" name="k" min="5" max="100" value="<%= k %>">
    </label>
    <button type="submit">Recomendar</button>
  </form>

  <% if (sel == null) { %>
    <div class="error">No existe un usuario con ese número. Prueba con un valor entre 1 y <%= maxId %>.</div>
  <% } else {
       String fav = sel.nombreGeneroFavorito();
       int aciertosCF = 0, aciertosRG = 0;
       for (FiltradoColaborativo.Recomendacion r : recs) if (r.generos.contains(fav)) aciertosCF++;
       for (RankingGeneral.Fila f : actual) if (f.generos.contains(fav)) aciertosRG++;
  %>
    <div class="tarjetas">
      <div class="tarjeta"><div class="num">#<%= sel.id %></div><div class="etq"><%= sel.edad %> años · <%= Html.esc(sel.pais) %></div></div>
      <div class="tarjeta"><div class="num"><%= Html.esc(fav) %></div><div class="etq">Género favorito</div></div>
      <div class="tarjeta"><div class="num"><%= sel.peliculasVistas %></div><div class="etq">Películas ya vistas</div></div>
      <div class="tarjeta"><div class="num"><%= vecinos.size() %></div><div class="etq">Usuarios similares usados</div></div>
    </div>

    <div class="dos-col">
      <div>
        <h2>Recomendación personalizada</h2>
        <div class="tabla-scroll">
          <table>
            <tr><th>#</th><th>Película</th><th>Géneros</th><th class="num">Predicción</th><th class="num">Apoyo</th><th title="Incluye su género favorito">★ gusto</th></tr>
            <% int pos = 1; for (FiltradoColaborativo.Recomendacion r : recs) { %>
            <tr>
              <td><%= pos++ %></td>
              <td><%= Html.esc(r.titulo) %> <span class="no">(<%= r.anio %>)</span></td>
              <td><%= Html.esc(r.generos) %></td>
              <td class="num"><%= String.format(Locale.US, "%.2f", r.prediccion) %></td>
              <td class="num"><%= r.apoyo %></td>
              <td><%= r.generos.contains(fav) ? "<span class='si'>●</span>" : "<span class='no'>–</span>" %></td>
            </tr>
            <% } %>
            <% if (recs.isEmpty()) { %><tr><td colspan="6">No hay suficientes datos de usuarios similares para este usuario.</td></tr><% } %>
          </table>
        </div>
        <p class="nota"><b><%= aciertosCF %> de <%= recs.size() %></b> recomendaciones incluyen su género favorito.</p>
      </div>

      <div>
        <h2>Sistema actual (ranking general)</h2>
        <div class="tabla-scroll">
          <table>
            <tr><th>#</th><th>Película</th><th>Géneros</th><th class="num">Promedio</th><th class="num">Votos</th><th title="Incluye su género favorito">★ gusto</th></tr>
            <% int pos2 = 1; for (RankingGeneral.Fila f : actual) { %>
            <tr>
              <td><%= pos2++ %></td>
              <td><%= Html.esc(f.titulo) %> <span class="no">(<%= f.anio %>)</span></td>
              <td><%= Html.esc(f.generos) %></td>
              <td class="num"><%= String.format(Locale.US, "%.2f", f.promedio) %></td>
              <td class="num"><%= f.votos %></td>
              <td><%= f.generos.contains(fav) ? "<span class='si'>●</span>" : "<span class='no'>–</span>" %></td>
            </tr>
            <% } %>
          </table>
        </div>
        <p class="nota"><b><%= aciertosRG %> de <%= actual.size() %></b> incluyen su género favorito. Es la misma lista para todos los usuarios.</p>
      </div>
    </div>

    <h2>Usuarios más parecidos</h2>
    <div class="tabla-scroll">
      <table>
        <tr><th>Usuario</th><th class="num">Similitud</th><th class="num">Películas en común</th>
            <th class="num">Edad</th><th>País</th><th>Género favorito</th></tr>
        <% int n = 0; for (FiltradoColaborativo.Vecino v : vecinos) { if (n++ == 8) break; %>
        <tr>
          <td><a href="recomendaciones.jsp?usuario=<%= v.perfil.id %>&k=<%= k %>" style="color:#e50914">#<%= v.perfil.id %></a></td>
          <td class="num"><%= String.format(Locale.US, "%.3f", v.similitud) %></td>
          <td class="num"><%= v.enComun %></td>
          <td class="num"><%= v.perfil.edad %></td>
          <td><%= Html.esc(v.perfil.pais) %></td>
          <td><%= Html.esc(v.perfil.nombreGeneroFavorito()) %></td>
        </tr>
        <% } %>
      </table>
    </div>
  <% } %>

  <details class="ayuda">
    <summary>¿Cómo funciona el algoritmo?</summary>
    <ul>
      <li><b>Similitud entre usuarios:</b> mezcla (50 / 50) dos medidas. Una compara las calificaciones de las películas que ambos vieron (coseno sobre puntuaciones centradas en la media de cada usuario). La otra compara sus perfiles de género (coseno entre vectores de afinidad).</li>
      <li><b>Vecinos:</b> se eligen los k usuarios con mayor similitud positiva.</li>
      <li><b>Predicción:</b> media del usuario + promedio ponderado por similitud de cuánto se desvía cada vecino de su propia media en esa película.</li>
      <li><b>Apoyo:</b> cuántos vecinos vieron la película. Solo se recomiendan películas con apoyo de al menos 2 vecinos.</li>
      <li>El ranking general (sistema actual) ordena por puntuación promedio global y no considera quién es el usuario.</li>
    </ul>
  </details>
<% } %>
</main>

<jsp:include page="/includes/pie.jsp"/>
</body>
</html>
