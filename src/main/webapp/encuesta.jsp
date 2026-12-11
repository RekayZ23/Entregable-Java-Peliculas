<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="java.util.*, com.streamflix.dao.*, com.streamflix.servicio.*" %>
<%
  request.setCharacterEncoding("UTF-8");
  List<String> errores = new ArrayList<>();
  String errorBD = null;

  String sistema = request.getParameter("sistema");
  if (!"Actual".equals(sistema)) sistema = "Propuesto";

  if ("POST".equalsIgnoreCase(request.getMethod())) {
      EncuestaDAO.Respuesta r = new EncuestaDAO.Respuesta();
      r.sistema = sistema;

      String pu = request.getParameter("usuario");
      if (pu != null && !pu.trim().isEmpty()) {
          try { r.idUsuario = Integer.parseInt(pu.trim()); } catch (NumberFormatException ex) { errores.add("El número de usuario no es válido."); }
      }
      for (int i = 0; i < 6; i++) {
          try {
              int v = Integer.parseInt(request.getParameter("p" + (i + 1)));
              if (v < 1 || v > 5) throw new NumberFormatException();
              r.p[i] = v;
          } catch (Exception ex) {
              errores.add("Responde la pregunta " + (i + 1) + " (" + EncuestaDAO.ETIQUETAS[i] + ").");
          }
      }
      try {
          r.recomendaria = Integer.parseInt(request.getParameter("p7"));
          if (r.recomendaria < 0 || r.recomendaria > 10) throw new NumberFormatException();
      } catch (Exception ex) {
          errores.add("Responde la pregunta 7 (probabilidad de recomendar, de 0 a 10).");
      }
      String pm = request.getParameter("minutos");
      if (pm != null && !pm.trim().isEmpty()) {
          try {
              int mm = Integer.parseInt(pm.trim());
              if (mm < 0 || mm > 240) throw new NumberFormatException();
              r.minutosElegir = mm;
          } catch (NumberFormatException ex) { errores.add("Los minutos deben estar entre 0 y 240."); }
      }
      String com = request.getParameter("comentario");
      if (com != null) { com = com.trim(); if (com.length() > 500) com = com.substring(0, 500); }
      r.comentario = com;

      if (errores.isEmpty()) {
          try {
              new EncuestaDAO().guardar(r);
              response.sendRedirect("encuesta.jsp?ok=1&sistema=" + sistema);
              return;
          } catch (Exception e) {
              errorBD = e.getClass().getSimpleName() + ": " + e.getMessage();
          }
      }
  }
  boolean ok = "1".equals(request.getParameter("ok"));
%>
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>StreamFlix · Encuesta de satisfacción</title>
  <link rel="stylesheet" href="<%= request.getContextPath() %>/css/estilo.css">
</head>
<body>
<jsp:include page="/includes/encabezado.jsp"><jsp:param name="activo" value="encuesta"/></jsp:include>

<main>
  <h1>Encuesta de satisfacción</h1>
  <div class="sub">Mide la opinión de los usuarios sobre las recomendaciones. Dura menos de dos minutos y es anónima.
    &nbsp;·&nbsp; <a href="encuesta_resultados.jsp" style="color:#e50914">Ver resultados</a></div>

<% if (ok) { %>
  <div class="ok">✔ ¡Gracias! Tu respuesta fue registrada.
    <a href="encuesta_resultados.jsp" style="color:#46d369">Ver resultados</a> ·
    <a href="encuesta.jsp?sistema=<%= sistema %>" style="color:#46d369">Responder otra</a></div>
<% } %>
<% if (!errores.isEmpty()) { %>
  <div class="error"><b>Revisa el formulario:</b><ul style="margin:6px 0 0 18px">
    <% for (String e : errores) { %><li><%= Html.esc(e) %></li><% } %></ul></div><br>
<% } %>
<% if (errorBD != null) { %>
  <div class="error"><b>No se pudo guardar la respuesta en la base de datos.</b><br><%= Html.esc(errorBD) %></div><br>
<% } %>

<% if (!ok) { %>
  <form method="post" action="encuesta.jsp">

    <div class="enc-bloque">
      <div class="texto"><b>Versión del sistema que evalúas</b><br>
        <small>En una prueba real la aplicación asigna la versión automáticamente; aquí se puede elegir.</small></div>
      <select name="sistema">
        <option value="Actual"<%= "Actual".equals(sistema) ? " selected" : "" %>>Sistema actual (ranking general)</option>
        <option value="Propuesto"<%= "Propuesto".equals(sistema) ? " selected" : "" %>>Sistema propuesto (personalizado)</option>
      </select>
      &nbsp; Número de usuario (opcional):
      <input type="number" name="usuario" min="1" style="width:110px" value="<%= Html.esc(request.getParameter("usuario")) %>">
    </div>

    <% for (int i = 0; i < 6; i++) {
         String sel = request.getParameter("p" + (i + 1));
    %>
    <div class="enc-bloque">
      <div class="texto"><b><%= i + 1 %>.</b> <%= Html.esc(EncuestaDAO.PREGUNTAS[i]) %>
        <small>(<%= EncuestaDAO.ETIQUETAS[i] %>)</small></div>
      <div class="escala">
        <% for (int v = 1; v <= 5; v++) { %>
        <label><input type="radio" name="p<%= i + 1 %>" value="<%= v %>"<%= String.valueOf(v).equals(sel) ? " checked" : "" %>><%= v %></label>
        <% } %>
      </div>
      <div class="extremos"><span>1 = Totalmente en desacuerdo</span><span>5 = Totalmente de acuerdo</span></div>
    </div>
    <% } %>

    <div class="enc-bloque">
      <div class="texto"><b>7.</b> ¿Qué tan probable es que recomiendes StreamFlix a un amigo o familiar?
        <small>(Recomendación)</small></div>
      <div class="escala">
        <% String sel7 = request.getParameter("p7");
           for (int v = 0; v <= 10; v++) { %>
        <label style="min-width:44px"><input type="radio" name="p7" value="<%= v %>"<%= String.valueOf(v).equals(sel7) ? " checked" : "" %>><%= v %></label>
        <% } %>
      </div>
      <div class="extremos"><span>0 = Nada probable</span><span>10 = Muy probable</span></div>
    </div>

    <div class="enc-bloque">
      <div class="texto"><b>8.</b> ¿Cuántos minutos tardaste hoy en decidir qué ver? <small>(opcional)</small></div>
      <input type="number" name="minutos" min="0" max="240" style="width:110px" value="<%= Html.esc(request.getParameter("minutos")) %>"> minutos
    </div>

    <div class="enc-bloque">
      <div class="texto"><b>9.</b> ¿Qué mejorarías de las recomendaciones? <small>(opcional)</small></div>
      <textarea name="comentario" maxlength="500"><%= Html.esc(request.getParameter("comentario")) %></textarea>
    </div>

    <div class="form-linea" style="border:0;background:none;padding:0"><button type="submit">Enviar encuesta</button></div>
  </form>
<% } %>
</main>

<jsp:include page="/includes/pie.jsp"/>
</body>
</html>
