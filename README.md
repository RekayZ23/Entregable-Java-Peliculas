# StreamFlix · Sistema de recomendación personalizado

Proyecto académico: sistema de recomendación de películas para una plataforma de streaming,
con técnicas de inteligencia artificial (k-means, filtrado colaborativo, sistema híbrido y árboles de decisión).
Aplicación web en **Java (JSP)** que lee datos de **SQL Server (Somee)**.

## Qué incluye

| Página | Contenido |
|---|---|
| Inicio | Panel con resumen de los datos |
| Patrones | Correlaciones de Pearson, género por edad / país / dispositivo |
| Perfiles | Perfil de cada usuario y segmentos con k-means |
| Recomendaciones | Filtrado colaborativo (usuarios similares) frente al ranking general |
| Características | Recomendación por género, director, década y duración; sistema híbrido |
| Árbol de decisión | Árbol propio (recursivo) y J48 de Weka; exportación a ARFF |
| Evaluación | Validación cruzada de 10 particiones y comparación con el sistema actual |
| Encuesta | Formulario de satisfacción y análisis de resultados |

## Estructura

```
src/main/java/com/streamflix/   código Java (db, dao, modelo, servicio)
src/main/webapp/                páginas JSP, estilos y WEB-INF/web.xml
sql/                            scripts de la base de datos (tabla Interacciones y encuesta demo)
pom.xml                         dependencias y empaquetado (WAR)
Dockerfile                      despliegue en la nube con Tomcat 10.1
db.properties.example           plantilla de credenciales para desarrollo local
```

## Base de datos

1. Crea una base de datos SQL Server (por ejemplo en Somee).
2. Ejecuta `sql/streamflix_interacciones.sql` (crea la tabla `Interacciones` con datos ficticios).
3. Opcional: `sql/streamflix_encuestas_demo.sql` carga 120 respuestas de demostración (ficticias) de la encuesta.

## Ejecutar en local (Eclipse)

1. Crea un *Dynamic Web Project* con Tomcat 10.1 o superior y copia `src/` dentro del proyecto.
2. Coloca `weka.jar` y `mssql-jdbc` en `src/main/webapp/WEB-INF/lib/` (o usa Maven con el `pom.xml`).
3. Copia `db.properties.example` como `src/main/java/db.properties` y escribe tus credenciales.
4. `Run As > Run on Server` y abre `http://localhost:8080/<nombre-del-proyecto>/`.

## Despliegue en la nube (Docker + Tomcat)

La aplicación se empaqueta con el `Dockerfile` (Maven + Tomcat 10.1, Java 17).
Las credenciales **no** van en el repositorio: se pasan como variables de entorno.

| Variable | Valor |
|---|---|
| `DB_SERVIDOR` | servidor de la base de datos (por ejemplo `xxxx.mssql.somee.com`) |
| `DB_NOMBRE` | nombre de la base de datos |
| `DB_USUARIO` | usuario |
| `DB_PASSWORD` | contraseña |

Ejemplo en Render: *New > Web Service* > conectar este repositorio > *Runtime: Docker* >
*Instance type: Free* > añadir las cuatro variables > *Create Web Service*.

Probar la imagen en local:

```bash
docker build -t streamflix .
docker run -p 8080:8080 -e DB_SERVIDOR=... -e DB_NOMBRE=... -e DB_USUARIO=... -e DB_PASSWORD=... streamflix
```

## Seguridad

- No subas `db.properties`, contraseñas ni archivos `.env` (ya están en `.gitignore`).
- Si una contraseña llegó a publicarse, cámbiala de inmediato.

## Nota sobre los datos

Los datos de usuarios, interacciones y encuestas son **ficticios**; las películas son reales (catálogo público).
