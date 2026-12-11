<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="java.util.*, com.streamflix.dao.*, com.streamflix.modelo.*, com.streamflix.servicio.*" %>
<%
  String error = null;
  Resumen r = null;
  List<Interaccion> ultimas = null;
  try {
      List<Interaccion> datos = Datos.obtener();
      r = Resumen.de(datos);
      ultimas = datos.subList(0, Math.min(15, datos.size()));
  } catch (Exception e) {
      error = e.getClass().getSimpleName() + ": " + e.getMessage();
  }
%>
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>StreamFlix · Panel de datos</title>
  <link rel="stylesheet" href="<%= request.getContextPath() %>/css/estilo.css">
</head>
<body>
<jsp:include page="/includes/encabezado.jsp"><jsp:param name="activo" value="inicio"/></jsp:include>

<main>
  <h1>Panel de datos</h1>
  <div class="sub">Resumen de la tabla <b>Interacciones</b> almacenada en Somee (SQL Server).</div>

<% if (error != null) { %>
  <div class="error">
    <b>No se pudo conectar a la base de datos.</b><br>
    <%= Html.esc(error) %>
  </div>
<% } else { %>
  <div class="ok">✔ Conexión a Somee establecida correctamente.</div>

  <div class="tarjetas">
    <div class="tarjeta"><div class="num"><%= r.totalFilas %></div><div class="etq">Interacciones</div></div>
    <div class="tarjeta"><div class="num"><%= r.usuarios %></div><div class="etq">Usuarios</div></div>
    <div class="tarjeta"><div class="num"><%= r.peliculas %></div><div class="etq">Películas</div></div>
    <div class="tarjeta"><div class="num"><%= String.format(java.util.Locale.US, "%.2f", r.calificacionPromedio) %> ★</div><div class="etq">Calificación promedio</div></div>
    <div class="tarjeta"><div class="num"><%= String.format(java.util.Locale.US, "%.1f", r.porcentajeCompletadas) %>%</div><div class="etq">Películas completadas</div></div>
    <div class="tarjeta"><div class="num"><%= r.horasVistas %> h</div><div class="etq">Horas vistas</div></div>
  </div>

  <h2>Visualizaciones por género</h2>
  <%
    int max = 1;
    for (int v : r.vistasPorGenero) if (v > max) max = v;
    for (int k = 0; k < 8; k++) {
        int pct = (int) Math.round(100.0 * r.vistasPorGenero[k] / max);
  %>
    <div class="barra-genero">
      <div class="nombre"><%= Interaccion.NOMBRES_GENEROS[k] %></div>
      <div class="fondo"><div class="valor" style="width:<%= pct %>%"></div></div>
      <div class="cant"><%= r.vistasPorGenero[k] %></div>
    </div>
  <% } %>

  <h2>Muestra de interacciones</h2>
  <div class="tabla-scroll">
    <table>
      <tr>
        <th>Usuario</th><th>Edad</th><th>País</th><th>Película</th><th>Año</th>
        <th>Calificación</th><th>Min. vistos</th><th>Dispositivo</th><th>Origen</th>
      </tr>
      <% for (Interaccion i : ultimas) { %>
      <tr>
        <td><%= i.getIdUsuario() %></td>
        <td><%= i.getEdad() %></td>
        <td><%= Html.esc(i.getPais()) %></td>
        <td><%= Html.esc(i.getTitulo()) %></td>
        <td><%= i.getAnio() %></td>
        <td><%= i.getCalificacion() == null ? "—" : i.getCalificacion() + " ★" %></td>
        <td><%= i.getMinutosVistos() %> / <%= i.getDuracionMin() %></td>
        <td><%= Html.esc(i.getDispositivo()) %></td>
        <td><%= Html.esc(i.getOrigenRecomendacion()) %></td>
      </tr>
      <% } %>
    </table>
  </div>
<% } %>
</main>

<jsp:include page="/includes/pie.jsp"/>
</body>
</html>
