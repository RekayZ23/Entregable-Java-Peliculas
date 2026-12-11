<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="java.util.*, com.streamflix.modelo.*, com.streamflix.servicio.*" %>
<%
  String error = null;
  ModeloArbol m = null;
  Perfil sel = null;
  int uid = 1, prof = 5, hoja = 20, maxId = 1;
  List<ModeloArbol.Item> recs = null;
  List<ArbolDecision.Regla> reglas = new ArrayList<>();
  EstructuraRecomendaciones.Nodo jerarquia = null;
  WekaJ48.Resultado weka = null;
  String errorWeka = null;
  try {
      try { uid = Integer.parseInt(request.getParameter("usuario").trim()); } catch (Exception ex) { uid = 1; }
      try { prof = Integer.parseInt(request.getParameter("prof").trim()); } catch (Exception ex) { prof = 5; }
      try { hoja = Integer.parseInt(request.getParameter("hoja").trim()); } catch (Exception ex) { hoja = 20; }
      prof = Math.max(1, Math.min(8, prof));
      hoja = Math.max(5, Math.min(200, hoja));

      m = ModeloArbol.obtener(prof, hoja);
      maxId = Collections.max(m.dataset.modelo.perfiles.keySet());
      sel = m.dataset.modelo.perfiles.get(uid);

      ArbolDecision.reglas(m.arbol.raiz, m.dataset.atributos, reglas);
      reglas.sort((a, b) -> b.n - a.n);

      if (sel != null) {
          recs = m.recomendar(sel, 10);
          jerarquia = EstructuraRecomendaciones.construir("Usuario #" + sel.id, recs);
      }
      try {
          weka = WekaJ48.entrenar(m.dataset, m.entrenamiento, m.prueba, hoja);
      } catch (Throwable t) {
          errorWeka = t.getClass().getSimpleName() + ": " + t.getMessage();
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
  <title>StreamFlix · Árbol de decisión</title>
  <link rel="stylesheet" href="<%= request.getContextPath() %>/css/estilo.css">
</head>
<body>
<jsp:include page="/includes/encabezado.jsp"><jsp:param name="activo" value="arbol"/></jsp:include>

<main>
  <h1>Árbol de decisión</h1>
  <div class="sub">Predice si a un usuario le gustará una película (puntuación de 4 o 5) a partir de sus características y las de la película.</div>

<% if (error != null) { %>
  <div class="error"><b>No se pudo preparar el modelo.</b><br><%= Html.esc(error) %></div>
<% } else {
     int[][] cf = m.confusion;
     int tp = cf[1][1], fp = cf[0][1], fn = cf[1][0];
     double precision = (tp + fp) == 0 ? 0 : 100.0 * tp / (tp + fp);
     double recall = (tp + fn) == 0 ? 0 : 100.0 * tp / (tp + fn);
     ArbolDecision.Nodo raiz = m.arbol.raiz;
%>

  <form class="form-linea" method="get" action="arbol.jsp">
    <label>Usuario (1 a <%= maxId %>)
      <input type="number" name="usuario" min="1" max="<%= maxId %>" value="<%= uid %>">
    </label>
    <label>Profundidad máx.
      <input type="number" name="prof" min="1" max="8" value="<%= prof %>">
    </label>
    <label>Mín. ejemplos por hoja
      <input type="number" name="hoja" min="5" max="200" value="<%= hoja %>">
    </label>
    <button type="submit">Actualizar</button>
  </form>

  <div class="tarjetas">
    <div class="tarjeta"><div class="num"><%= m.dataset.ejemplos.size() %></div><div class="etq">Ejemplos (<%= String.format(Locale.US, "%.1f", m.dataset.porcentajePositivos()) %>% «le gusta»)</div></div>
    <div class="tarjeta"><div class="num"><%= String.format(Locale.US, "%.1f", m.exactitud) %>%</div><div class="etq">Exactitud en prueba (30 %)</div></div>
    <div class="tarjeta"><div class="num"><%= String.format(Locale.US, "%.1f", m.lineaBase) %>%</div><div class="etq">Línea base (clase mayoritaria)</div></div>
    <div class="tarjeta"><div class="num"><%= ArbolDecision.contarNodos(raiz) %></div><div class="etq">Nodos · <%= ArbolDecision.contarHojas(raiz) %> hojas · profundidad <%= ArbolDecision.profundidad(raiz) %></div></div>
  </div>

  <h2>Árbol construido (implementación propia)</h2>
  <div class="arbol"><%= ArbolDecision.aHtml(raiz, m.dataset.atributos) %></div>
  <p class="nota">Cada hoja muestra la probabilidad de que le guste la película a los ejemplos que llegan hasta ella y cuántos son (n).</p>

  <h2>Reglas más frecuentes</h2>
  <div class="tabla-scroll">
    <table>
      <tr><th>Condición</th><th class="num">Ejemplos</th><th class="num">P(le gusta)</th><th>Conclusión</th></tr>
      <% int cuenta = 0; for (ArbolDecision.Regla r : reglas) { if (cuenta++ == 8) break; %>
      <tr>
        <td style="white-space:normal"><%= Html.esc(r.condicion) %></td>
        <td class="num"><%= r.n %></td>
        <td class="num"><%= Math.round(100 * r.prob) %>%</td>
        <td><span class="<%= r.gusta ? "si" : "no" %>"><%= r.gusta ? "Le gusta" : "No le gusta" %></span></td>
      </tr>
      <% } %>
    </table>
  </div>

  <h2>Evaluación en el conjunto de prueba</h2>
  <div class="dos-col">
    <div class="tabla-scroll">
      <table class="confusion">
        <tr><th></th><th>Predicho: No</th><th>Predicho: Sí</th></tr>
        <tr><th>Real: No</th><td><%= cf[0][0] %></td><td><%= cf[0][1] %></td></tr>
        <tr><th>Real: Sí</th><td><%= cf[1][0] %></td><td><%= cf[1][1] %></td></tr>
      </table>
    </div>
    <div>
      <div class="resumen-lista">
        Precisión (de lo que predice «le gusta», cuánto acierta): <b><%= String.format(Locale.US, "%.1f", precision) %>%</b><br>
        Sensibilidad (de lo que sí le gusta, cuánto detecta): <b><%= String.format(Locale.US, "%.1f", recall) %>%</b>
      </div>
      <p class="nota">Esta es una sola partición 70 / 30. La validación cruzada completa viene en el módulo de evaluación.</p>
    </div>
  </div>

  <h2>Referencia: J48 de Weka</h2>
  <% if (weka != null) { %>
    <p class="nota" style="margin-bottom:10px">Mismo conjunto de entrenamiento y prueba. Exactitud: <b><%= String.format(Locale.US, "%.1f", weka.exactitud) %>%</b> · hojas: <%= weka.hojas %> · tamaño: <%= weka.tamano %></p>
    <pre class="weka"><%= Html.esc(weka.arbolTexto) %></pre>
  <% } else { %>
    <div class="error">No se pudo ejecutar Weka: <%= Html.esc(errorWeka) %>. Revisa que <code>weka.jar</code> esté en WEB-INF/lib.</div>
  <% } %>
  <p><a class="btn-link" href="arff.jsp">Descargar datos en formato ARFF (Weka)</a></p>

  <h2>Recomendaciones del árbol para un usuario</h2>
  <% if (sel == null) { %>
    <div class="error">No existe un usuario con ese número. Prueba con un valor entre 1 y <%= maxId %>.</div>
  <% } else {
       String fav = sel.nombreGeneroFavorito();
       int aciertos = 0;
       for (ModeloArbol.Item it : recs) if (it.generos.contains(fav)) aciertos++;
  %>
    <div class="dos-col">
      <div>
        <div class="tabla-scroll">
          <table>
            <tr><th>#</th><th>Película</th><th>Géneros</th><th class="num">P(le gusta)</th><th title="Incluye su género favorito">★ gusto</th></tr>
            <% int pos = 1; for (ModeloArbol.Item it : recs) { %>
            <tr>
              <td><%= pos++ %></td>
              <td><%= Html.esc(it.titulo) %> <span class="no">(<%= it.anio %>)</span></td>
              <td><%= Html.esc(it.generos) %></td>
              <td class="num"><%= Math.round(100 * it.probabilidad) %>%</td>
              <td><%= it.generos.contains(fav) ? "<span class='si'>●</span>" : "<span class='no'>–</span>" %></td>
            </tr>
            <% } %>
          </table>
        </div>
        <p class="nota"><b><%= aciertos %> de <%= recs.size() %></b> incluyen su género favorito (<%= Html.esc(fav) %>).</p>
      </div>
      <div>
        <div class="arbol"><ul style="border-left:0;margin-left:0;padding-left:0"><%= EstructuraRecomendaciones.aHtml(jerarquia) %></ul></div>
        <p class="nota">Estructura recorrida recursivamente: usuario → género → década → película.
          Total: <b><%= EstructuraRecomendaciones.contarPeliculas(jerarquia) %></b> películas,
          profundidad <b><%= EstructuraRecomendaciones.profundidad(jerarquia) %></b>,
          mejor probabilidad <b><%= Math.round(100 * EstructuraRecomendaciones.mejorPuntaje(jerarquia)) %>%</b>.</p>
      </div>
    </div>
  <% } %>

  <details class="ayuda">
    <summary>¿Qué datos usa el árbol y cómo funciona?</summary>
    <ul>
      <li><b>Ejemplo:</b> un par (usuario, película). <b>Clase:</b> «le gusta» si la puntuación fue 4 o 5; no le gusta en los demás casos, incluidas las películas abandonadas.</li>
      <li><b>Variables del usuario:</b> edad, país, suscripción y dispositivo habitual. <b>De la película:</b> duración, año y los 8 indicadores de género (g_…).</li>
      <li><b>afinidad_genero:</b> fracción del tiempo que el usuario dedica a los géneros de la película. <b>puntuacion_genero:</b> su puntuación media en esos géneros. Ambas se calculan sin contar la propia película del ejemplo, para no dar la respuesta al modelo.</li>
      <li><b>Construcción (recursiva):</b> en cada nodo se elige la pregunta con mejor razón de ganancia de información y se repite el proceso en cada rama, hasta llegar a una hoja pura, a la profundidad máxima o a muy pocos ejemplos.</li>
      <li><b>Recomendar:</b> para cada película que el usuario no ha visto se arma su vector de variables, se baja por el árbol (recursivamente) hasta una hoja y se usa su probabilidad de «le gusta» para ordenar.</li>
      <li>Weka (J48) se incluye como referencia para contrastar el árbol propio con la implementación estándar de C4.5.</li>
    </ul>
  </details>
<% } %>
</main>

<jsp:include page="/includes/pie.jsp"/>
</body>
</html>
