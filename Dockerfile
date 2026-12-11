# ---------- 1) Compilar el WAR con Maven ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# ---------- 2) Ejecutarlo en Tomcat 10.1 (Jakarta EE 10) ----------
FROM tomcat:10.1-jdk17-temurin
RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=build /app/target/StreamFlixRecomendador.war /usr/local/tomcat/webapps/ROOT.war

# Memoria limitada (planes gratuitos de ~512 MB) y silenciar un aviso de Weka con Java 17
ENV JAVA_OPTS="-Xmx300m --add-opens java.base/java.lang=ALL-UNNAMED"
EXPOSE 8080

# Los servicios en la nube indican el puerto en la variable PORT; Tomcat usa 8080 si no existe
CMD ["sh", "-c", "sed -i \"s/port=\\\"8080\\\"/port=\\\"${PORT:-8080}\\\"/\" /usr/local/tomcat/conf/server.xml && exec catalina.sh run"]
