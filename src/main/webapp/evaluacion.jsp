<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="java.util.*, com.streamflix.servicio.*" %>
<%!
  private String f(Evaluacion.Serie s, int d) {
      if (s == null || Double.isNaN(s.media())) return "—";
      return String.format(Locale.US, "%." + d + "f", s.media()) + " ± " + String.format(Locale.US, "%." + d + "f", s.desv());
  }
  private double m(Evaluacion.Serie s) {
      return (s == null || Double.isNaN(s.media())) ? 0 : s.media();
  }
  private String mejora(double valor, double base) {
      if (base <= 0) return "—";
      return String.format(Locale.US, "%+.0f", 100.0 * (valor - base) / base) + " %";
  }
%>
<%
  String error = null;
  Evaluacion.Resultado r = null;
  int folds = 10;
  try {
      try { folds = Integer.parseInt(request.getParameter("folds").trim()); } catch (Exception ex) { folds = 10; }
      folds = Math.max(3, Math.min(10, folds));
      r = Evaluacion.obtener(folds);
  } catch (Exception e) {
      error = e.getClass().getSimpleName() + ": " + e.getMessage();
  }
%>
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>StreamFlix · Evaluación del sistema</title>
  <link rel="stylesheet" href="<%= request.getContextPath() %>/css/estilo.css">
</head>
<body>
<jsp:include page="/includes/encabezado.jsp"><jsp:param name="activo" value="evaluacion"/></jsp:include>

<main>
  <h1>Evaluación del sistema</h1>
  <div class="sub">Validación cruzada y comparación del sistema propuesto con el sistema actual de StreamFlix.</div>

<% if (error != null) { %>
  <div class="error"><b>No se pudo ejecutar la evaluación.</b><br><%= Html.esc(error) %></div>
<% } else {
     Map<String, Evaluacion.Serie> p10 = r.de(Evaluacion.M_P10);
     Map<String, Evaluacion.Serie> minutos = r.de(Evaluacion.M_MIN);
     Map<String, Evaluacion.Serie> calif = r.de(Evaluacion.M_CALIF);
     double bP = m(p10.get(Evaluacion.ACTUAL));
     double bMin = m(minutos.get(Evaluacion.ACTUAL));
     String mejorNombre = Evaluacion.ACTUAL;
     for (Map.Entry<String, Evaluacion.Serie> e : p10.entrySet()) if (m(e.getValue()) > m(p10.get(mejorNombre))) mejorNombre = e.getKey();
%>

  <form class="form-linea" method="get" action="evaluacion.jsp">
    <label>Particiones (k)
      <input type="number" name="folds" min="3" max="10" value="<%= folds %>">
    </label>
    <button type="submit">Recalcular</button>
  </form>

  <div class="tarjetas">
    <div class="tarjeta"><div class="num"><%= r.folds %></div><div class="etq">Particiones (cross-validation)</div></div>
    <div class="tarjeta"><div class="num"><%= r.interacciones %></div><div class="etq">Interacciones evaluadas</div></div>
    <div class="tarjeta"><div class="num"><%= mejorNombre.equals(Evaluacion.ACTUAL) ? "—" : mejora(m(p10.get(mejorNombre)), bP) %></div><div class="etq">Precisión@10 de «<%= Html.esc(mejorNombre) %>» frente al sistema actual</div></div>
    <div class="tarjeta"><div class="num"><%= String.format(Locale.US, "%.1f", r.milisegundos / 1000.0) %> s</div><div class="etq">Tiempo de cálculo</div></div>
  </div>

  <h2>1. Comparación con el sistema actual (Top-10 recomendaciones)</h2>
  <div class="tabla-scroll">
    <table>
      <tr>
        <th>Sistema</th><th class="num">Precisión@10 (%)</th><th class="num">Sensibilidad@10 (%)</th>
        <th class="num">Tasa de acierto (%)</th><th class="num">nDCG@10 (%)</th>
        <th class="num">Mejora en precisión</th>
      </tr>
      <% for (String nombre : p10.keySet()) {
           boolean actual = nombre.equals(Evaluacion.ACTUAL);
      %>
      <tr<%= actual ? " style='background:#2a1a1a'" : "" %>>
        <td><%= Html.esc(nombre) %></td>
        <td class="num"><%= f(p10.get(nombre), 2) %></td>
        <td class="num"><%= f(r.de(Evaluacion.M_R10).get(nombre), 1) %></td>
        <td class="num"><%= f(r.de(Evaluacion.M_HIT).get(nombre), 1) %></td>
        <td class="num"><%= f(r.de(Evaluacion.M_NDCG).get(nombre), 1) %></td>
        <td class="num"><%= actual ? "—" : mejora(m(p10.get(nombre)), bP) %></td>
      </tr>
      <% } %>
    </table>
  </div>
  <p class="nota">Media ± desviación estándar entre las <%= r.folds %> particiones. Una recomendación es un acierto si el usuario vio la película en la partición de prueba y le dio 4 o 5 (o la vio completa sin calificar).</p>

  <h2>2. Satisfacción y tiempo de visualización (indicadores indirectos)</h2>
  <div class="tabla-scroll">
    <table>
      <tr>
        <th>Sistema</th><th class="num">Puntuación media de lo recomendado y visto (1–5)</th>
        <th class="num">Minutos vistos atribuibles por usuario</th><th class="num">Mejora en minutos</th><th>Minutos</th>
      </tr>
      <%
        double maxMin = 1;
        for (Evaluacion.Serie s : minutos.values()) maxMin = Math.max(maxMin, m(s));
        for (String nombre : minutos.keySet()) {
           boolean actual = nombre.equals(Evaluacion.ACTUAL);
           int w = (int) Math.round(100 * m(minutos.get(nombre)) / maxMin);
      %>
      <tr<%= actual ? " style='background:#2a1a1a'" : "" %>>
        <td><%= Html.esc(nombre) %></td>
        <td class="num"><%= f(calif.get(nombre), 2) %></td>
        <td class="num"><%= f(minutos.get(nombre), 1) %></td>
        <td class="num"><%= actual ? "—" : mejora(m(minutos.get(nombre)), bMin) %></td>
        <td class="celda-barra"><span class="mini" style="width:<%= w %>px"></span></td>
      </tr>
      <% } %>
    </table>
  </div>
  <p class="nota">Con datos históricos no se puede medir la satisfacción real: se usan indicadores indirectos. «Minutos atribuibles» suma los minutos que el usuario vio de las películas que el sistema le habría recomendado. La satisfacción real se mide con la encuesta (próximo entregable).</p>

  <h2>3. Clasificación: ¿le gustará la película?</h2>
  <div class="tabla-scroll">
    <table>
      <tr><th>Modelo</th><th class="num">Exactitud (%)</th><th class="num">Precisión (%)</th><th class="num">Sensibilidad (%)</th><th class="num">F1 (%)</th></tr>
      <% for (String nombre : new String[] {Evaluacion.BASE, Evaluacion.ARBOL_PROPIO, Evaluacion.J48}) { %>
      <tr>
        <td><%= Html.esc(nombre) %></td>
        <td class="num"><%= f(r.de(Evaluacion.M_EXACTITUD).get(nombre), 1) %></td>
        <td class="num"><%= f(r.de(Evaluacion.M_PRECISION).get(nombre), 1) %></td>
        <td class="num"><%= f(r.de(Evaluacion.M_SENSIBILIDAD).get(nombre), 1) %></td>
        <td class="num"><%= f(r.de(Evaluacion.M_F1).get(nombre), 1) %></td>
      </tr>
      <% } %>
    </table>
  </div>
  <% if (r.errorWeka != null) { %><p class="nota">Weka no pudo ejecutarse: <%= Html.esc(r.errorWeka) %></p><% } %>

  <h2>4. Error al predecir la puntuación</h2>
  <div class="tabla-scroll">
    <table>
      <tr><th>Método</th><th class="num">RMSE</th><th class="num">MAE</th></tr>
      <% for (String nombre : r.de(Evaluacion.M_RMSE).keySet()) { %>
      <tr>
        <td><%= Html.esc(nombre) %></td>
        <td class="num"><%= f(r.de(Evaluacion.M_RMSE).get(nombre), 3) %></td>
        <td class="num"><%= f(r.de(Evaluacion.M_MAE).get(nombre), 3) %></td>
      </tr>
      <% } %>
    </table>
  </div>
  <p class="nota">Menor es mejor. Las puntuaciones tienen mucho ruido natural, así que el error de todos los métodos es parecido; lo que más importa para el negocio es el orden de la lista (sección 1).</p>

  <h2>5. Resultado de cada partición (precisión@10, %)</h2>
  <div class="tabla-scroll">
    <table>
      <tr>
        <th>Sistema</th>
        <% for (int i = 1; i <= r.folds; i++) { %><th class="num">F<%= i %></th><% } %>
      </tr>
      <% for (String nombre : p10.keySet()) { %>
      <tr>
        <td><%= Html.esc(nombre) %></td>
        <% for (double v : p10.get(nombre).v) { %><td class="num"><%= Double.isNaN(v) ? "—" : String.format(Locale.US, "%.1f", v) %></td><% } %>
      </tr>
      <% } %>
    </table>
  </div>

  <details class="ayuda">
    <summary>¿Cómo se evaluó?</summary>
    <ul>
      <li><b>Validación cruzada de <%= r.folds %> particiones:</b> las interacciones se mezclan y se dividen en <%= r.folds %> grupos. Cada grupo se usa una vez como prueba y los demás como entrenamiento. En cada vuelta los perfiles, el árbol y los recomendadores se reconstruyen solo con el entrenamiento.</li>
      <li><b>Acierto en el Top-10:</b> para cada usuario con película(s) en la partición de prueba, se genera su lista de 10 recomendaciones entre las películas que no vio en el entrenamiento y se compara con lo que realmente vio y le gustó.</li>
      <li><b>Precisión@10:</b> aciertos entre 10. <b>Sensibilidad@10:</b> aciertos entre las películas que sí le gustaron. <b>Tasa de acierto:</b> usuarios con al menos un acierto. <b>nDCG@10:</b> premia que los aciertos estén arriba de la lista.</li>
      <li><b>Referencias:</b> la selección aleatoria marca el piso. El sistema actual es el ranking general (igual para todos los usuarios).</li>
      <li><b>Limitaciones:</b> los datos son ficticios y esta evaluación es offline. Solo se puede comprobar lo que los usuarios sí vieron; la mejora real en satisfacción y tiempo de visualización requiere una prueba A/B con usuarios reales.</li>
    </ul>
  </details>
<% } %>
</main>

<jsp:include page="/includes/pie.jsp"/>
</body>
</html>
