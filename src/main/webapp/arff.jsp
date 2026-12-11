<%@ page contentType="text/plain; charset=UTF-8" pageEncoding="UTF-8" import="com.streamflix.servicio.*" %><%
  response.setHeader("Content-Disposition", "attachment; filename=\"streamflix_gusta.arff\"");
  try {
      out.print(WekaJ48.arff(DatasetArbol.obtener()));
  } catch (Throwable t) {
      out.print("% Error al generar el ARFF: " + t);
  }
%>