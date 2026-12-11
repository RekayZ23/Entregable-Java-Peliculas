<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="java.util.*, com.streamflix.modelo.*, com.streamflix.servicio.*" %>
<%
  String error = null;
  ModeloRecomendador m = null;
  Perfil sel = null;
  int uid = 1, k = 30, peso = 30, maxId = 1;
  List<RecomendadorHibrido.Item> hib = null;
  List<FiltradoColaborativo.Recomendacion> soloCF = null;
  List<RecomendadorPorContenido.Item> soloCont = null;
  List<RankingGeneral.Fila> actual = null;
  List<Map.Entry<String, Double>> gustos = null;
  try {
      m = ModeloRecomendador.obtener();
      maxId = Collections.max(m.perfiles.keySet());
      try { uid = Integer.parseInt(request.getParameter("usuario").trim()); } catch (Exception ex) { uid = 1; }
      try { k = Integer.parseInt(request.getParameter("k").trim()); } catch (Exception ex) { k = 30; }
      try { peso = Integer.parseInt(request.getParameter("peso").trim()); } catch (Exception ex) { peso = 30; }
      k = Math.max(5, Math.min(100, k));
      peso = Math.max(0, Math.min(100, peso));
      sel = m.perfiles.get(uid);
      if (sel != null) {
          RecomendadorPorContenido rc = new RecomendadorPorContenido(m);
          hib = new RecomendadorHibrido(m, peso / 100.0, k).recomendar(sel, 10);
          soloCF = new FiltradoColaborativo(m).recomendar(sel, k, 10, 2);
          soloCont = rc.recomendar(sel, 10);
          actual = new RankingGeneral(m).top(sel, 10);
          gustos = new ArrayList<>(rc.perfilGustos(sel).entrySet());
          gustos.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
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
  <title>StreamFlix · Recomendación por características</title>
  <link rel="stylesheet" href="<%= request.getContextPath() %>/css/estilo.css">
</head>
<body>
<jsp:include page="/includes/encabezado.jsp"><jsp:param name="activo" value="caracteristicas"/></jsp:include>

<main>
  <h1>Recomendación por características</h1>
  <div class="sub">Se usan el género, el director, la década y la duración de las películas, y se combinan con el filtrado colaborativo (sistema híbrido).</div>

<% if (error != null) { %>
  <div class="error"><b>No se pudo leer la base de datos.</b><br><%= Html.esc(error) %></div>
<% } else { %>

  <form class="form-linea" method="get" action="caracteristicas.jsp">
    <label>Usuario (1 a <%= maxId %>)
      <input type="number" name="usuario" min="1" max="<%= maxId %>" value="<%= uid %>">
    </label>
    <label>Peso del colaborativo (%)
      <input type="number" name="peso" min="0" max="100" value="<%= peso %>">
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
       int aHib = 0, aCF = 0, aCont = 0, aRG = 0;
       for (RecomendadorHibrido.Item x : hib) if (x.generos.contains(fav)) aHib++;
       for (FiltradoColaborativo.Recomendacion x : soloCF) if (x.generos.contains(fav)) aCF++;
       for (RecomendadorPorContenido.Item x : soloCont) if (x.generos.contains(fav)) aCont++;
       for (RankingGeneral.Fila x : actual) if (x.generos.contains(fav)) aRG++;
       double maxG = 0;
       for (int i = 0; i < Math.min(8, gustos.size()); i++) maxG = Math.max(maxG, gustos.get(i).getValue());
  %>
    <div class="tarjetas">
      <div class="tarjeta"><div class="num">#<%= sel.id %></div><div class="etq"><%= sel.edad %> años · <%= Html.esc(sel.pais) %></div></div>
      <div class="tarjeta"><div class="num"><%= aHib %>/10</div><div class="etq">Híbrido: en su género favorito (<%= Html.esc(fav) %>)</div></div>
      <div class="tarjeta"><div class="num"><%= aCF %>/10</div><div class="etq">Solo colaborativo</div></div>
      <div class="tarjeta"><div class="num"><%= aCont %>/10</div><div class="etq">Solo características</div></div>
      <div class="tarjeta"><div class="num"><%= aRG %>/10</div><div class="etq">Ranking general (actual)</div></div>
    </div>

    <h2>Lo que más le gusta a este usuario</h2>
    <% for (int i = 0; i < Math.min(8, gustos.size()); i++) {
         Map.Entry<String, Double> g = gustos.get(i);
         if (g.getValue() <= 0) break;
         int w = maxG == 0 ? 0 : (int) Math.round(100 * g.getValue() / maxG);
    %>
    <div class="barra-genero">
      <div class="nombre" style="width:210px"><%= Html.esc(Caracteristicas.describir(g.getKey())) %></div>
      <div class="fondo"><div class="valor" style="width:<%= w %>%"></div></div>
    </div>
    <% } %>
    <p class="nota">Peso de cada característica según las películas que vio y cuánto las puntuó (lo que rechazó resta).</p>

    <h2>Recomendación híbrida (colaborativo <%= peso %> % · características <%= 100 - peso %> %)</h2>
    <div class="tabla-scroll">
      <table>
        <tr><th>#</th><th>Película</th><th>Géneros</th><th class="num">Puntaje</th>
            <th class="num">Colaborativo</th><th class="num">Características</th><th>Por qué</th></tr>
        <% int pos = 1; for (RecomendadorHibrido.Item x : hib) { %>
        <tr>
          <td><%= pos++ %></td>
          <td><%= Html.esc(x.titulo) %> <span class="no">(<%= x.anio %>)</span></td>
          <td><%= Html.esc(x.generos) %></td>
          <td class="num"><b><%= String.format(Locale.US, "%.0f", 100 * x.puntaje) %></b> / 100</td>
          <td class="num"><%= x.prediccionCF == null ? "—" : String.format(Locale.US, "%.2f ★", x.prediccionCF) %></td>
          <td class="num"><%= String.format(Locale.US, "%.2f", x.similitudContenido) %></td>
          <td><%= Html.esc(x.motivos) %></td>
        </tr>
        <% } %>
      </table>
    </div>
    <p class="nota">«Colaborativo» es la puntuación que predicen los usuarios parecidos (— si hay pocos datos). «Características» es la similitud coseno con el perfil de gustos, de −1 a 1.</p>

    <div class="dos-col">
      <div>
        <h2>Solo filtrado colaborativo</h2>
        <div class="tabla-scroll"><table>
          <tr><th>#</th><th>Película</th><th>Géneros</th></tr>
          <% int p1 = 1; for (FiltradoColaborativo.Recomendacion x : soloCF) { %>
          <tr><td><%= p1++ %></td><td><%= Html.esc(x.titulo) %></td>
              <td><%= Html.esc(x.generos) %> <%= x.generos.contains(fav) ? "<span class='si'>●</span>" : "" %></td></tr>
          <% } %>
        </table></div>
      </div>
      <div>
        <h2>Solo características</h2>
        <div class="tabla-scroll"><table>
          <tr><th>#</th><th>Película</th><th>Géneros</th></tr>
          <% int p2 = 1; for (RecomendadorPorContenido.Item x : soloCont) { %>
          <tr><td><%= p2++ %></td><td><%= Html.esc(x.titulo) %></td>
              <td><%= Html.esc(x.generos) %> <%= x.generos.contains(fav) ? "<span class='si'>●</span>" : "" %></td></tr>
          <% } %>
        </table></div>
      </div>
    </div>
    <p class="nota"><span class="si">●</span> = incluye su género favorito.</p>
  <% } %>

  <details class="ayuda">
    <summary>¿Cómo funciona?</summary>
    <ul>
      <li><b>Características de una película:</b> cada género (peso 1,0), el director (0,5), la década (0,3) y la duración corta / media / larga (0,3).</li>
      <li><b>Perfil de gustos:</b> suma de los vectores de las películas que el usuario vio, multiplicados por (puntuación − 3). Lo que le gustó suma, lo que abandonó o puntuó bajo resta.</li>
      <li><b>Similitud:</b> coseno entre ese perfil y cada película que aún no vio.</li>
      <li><b>Híbrido:</b> puntaje = peso × colaborativo + (1 − peso) × características, ambos escalados de 0 a 1. Si el colaborativo no tiene datos para una película, usa un valor neutro y decide la parte de características.</li>
      <li>La parte de características permite recomendar películas poco vistas por los demás, algo que el filtrado colaborativo solo no logra.</li>
    </ul>
  </details>
<% } %>
</main>

<jsp:include page="/includes/pie.jsp"/>
</body>
</html>
