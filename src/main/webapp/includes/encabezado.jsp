<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%
  String ctx = request.getContextPath();
  String activo = request.getParameter("activo") == null ? "" : request.getParameter("activo");
%>
<header class="barra">
  <a class="logo" href="<%= ctx %>/index.jsp">STREAMFLIX</a>
  <nav>
    <a href="<%= ctx %>/index.jsp" class="<%= "inicio".equals(activo) ? "activo" : "" %>">Inicio</a>
    <a href="<%= ctx %>/patrones.jsp" class="<%= "patrones".equals(activo) ? "activo" : "" %>">Patrones</a>
    <a href="<%= ctx %>/perfiles.jsp" class="<%= "perfiles".equals(activo) ? "activo" : "" %>">Perfiles</a>
    <a href="<%= ctx %>/recomendaciones.jsp" class="<%= "recomendaciones".equals(activo) ? "activo" : "" %>">Recomendaciones</a>
    <a href="<%= ctx %>/caracteristicas.jsp" class="<%= "caracteristicas".equals(activo) ? "activo" : "" %>">Características</a>
    <a href="<%= ctx %>/arbol.jsp" class="<%= "arbol".equals(activo) ? "activo" : "" %>">Árbol de decisión</a>
    <a href="<%= ctx %>/evaluacion.jsp" class="<%= "evaluacion".equals(activo) ? "activo" : "" %>">Evaluación</a>
    <a href="<%= ctx %>/encuesta.jsp" class="<%= "encuesta".equals(activo) ? "activo" : "" %>">Encuesta</a>
  </nav>
</header>
