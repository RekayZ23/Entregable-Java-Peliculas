/* ============================================================
   StreamFlix - Tabla única "Interacciones" + datos ficticios
   Motor: SQL Server (Somee). Sin comandos GO, se ejecuta de una vez.
   Genera ~300 usuarios x 40 películas -> aprox. 3000-4000 filas
   ============================================================ */

IF OBJECT_ID('tempdb..#Cruce')     IS NOT NULL DROP TABLE #Cruce;
IF OBJECT_ID('tempdb..#Usuarios')  IS NOT NULL DROP TABLE #Usuarios;
IF OBJECT_ID('tempdb..#Peliculas') IS NOT NULL DROP TABLE #Peliculas;
IF OBJECT_ID('dbo.Interacciones', 'U') IS NOT NULL DROP TABLE dbo.Interacciones;

CREATE TABLE dbo.Interacciones (
    id_registro          INT IDENTITY(1,1) PRIMARY KEY,
    -- Datos del usuario
    id_usuario           INT          NOT NULL,
    edad                 INT          NOT NULL,
    pais                 VARCHAR(30)  NOT NULL,
    tipo_suscripcion     VARCHAR(20)  NOT NULL,   -- Basico / Estandar / Premium
    -- Datos de la película
    id_pelicula          INT          NOT NULL,
    titulo               VARCHAR(100) NOT NULL,
    anio                 INT          NOT NULL,
    duracion_min         INT          NOT NULL,
    director             VARCHAR(60)  NOT NULL,
    es_accion            BIT          NOT NULL,
    es_comedia           BIT          NOT NULL,
    es_drama             BIT          NOT NULL,
    es_terror            BIT          NOT NULL,
    es_ciencia_ficcion   BIT          NOT NULL,
    es_romance           BIT          NOT NULL,
    es_animacion         BIT          NOT NULL,
    es_documental        BIT          NOT NULL,
    -- Datos de la interacción
    calificacion         INT          NULL,       -- 1 a 5 (NULL si abandonó la película)
    minutos_vistos       INT          NOT NULL,
    completada           BIT          NOT NULL,   -- 1 si vio >= 90%
    dispositivo          VARCHAR(20)  NOT NULL,
    origen_recomendacion VARCHAR(30)  NOT NULL,   -- Ranking general / Busqueda manual / Categoria genero
    fecha_visualizacion  DATE         NOT NULL
);

/* ---------- Catálogo de películas (datos reales de internet) ---------- */
CREATE TABLE #Peliculas (
    id_pelicula INT, titulo VARCHAR(100), anio INT, duracion_min INT, director VARCHAR(60),
    acc BIT, com BIT, dra BIT, ter BIT, sf BIT, rom BIT, ani BIT, doc BIT
);

INSERT INTO #Peliculas VALUES
-- id, titulo, anio, duracion, director, acc, com, dra, ter, sf, rom, ani, doc
(1,  'The Dark Knight',              2008, 152, 'Christopher Nolan',    1,0,1,0,0,0,0,0),
(2,  'Mad Max: Fury Road',           2015, 120, 'George Miller',        1,0,0,0,1,0,0,0),
(3,  'John Wick',                    2014, 101, 'Chad Stahelski',       1,0,0,0,0,0,0,0),
(4,  'Gladiator',                    2000, 155, 'Ridley Scott',         1,0,1,0,0,0,0,0),
(5,  'Die Hard',                     1988, 132, 'John McTiernan',       1,0,0,0,0,0,0,0),
(6,  'The Mask',                     1994, 101, 'Chuck Russell',        0,1,0,0,0,0,0,0),
(7,  'Superbad',                     2007, 113, 'Greg Mottola',         0,1,0,0,0,0,0,0),
(8,  'The Hangover',                 2009, 100, 'Todd Phillips',        0,1,0,0,0,0,0,0),
(9,  'Bridesmaids',                  2011, 125, 'Paul Feig',            0,1,0,0,0,1,0,0),
(10, 'Home Alone',                   1990, 103, 'Chris Columbus',       0,1,0,0,0,0,0,0),
(11, 'The Shawshank Redemption',     1994, 142, 'Frank Darabont',       0,0,1,0,0,0,0,0),
(12, 'Forrest Gump',                 1994, 142, 'Robert Zemeckis',      0,1,1,0,0,1,0,0),
(13, 'Parasite',                     2019, 132, 'Bong Joon-ho',         0,1,1,0,0,0,0,0),
(14, 'Schindler''s List',            1993, 195, 'Steven Spielberg',     0,0,1,0,0,0,0,0),
(15, 'Whiplash',                     2014, 106, 'Damien Chazelle',      0,0,1,0,0,0,0,0),
(16, 'The Conjuring',                2013, 112, 'James Wan',            0,0,0,1,0,0,0,0),
(17, 'Hereditary',                   2018, 127, 'Ari Aster',            0,0,1,1,0,0,0,0),
(18, 'It',                           2017, 135, 'Andy Muschietti',      0,0,0,1,0,0,0,0),
(19, 'A Quiet Place',                2018,  90, 'John Krasinski',       0,0,1,1,1,0,0,0),
(20, 'Get Out',                      2017, 104, 'Jordan Peele',         0,0,0,1,0,0,0,0),
(21, 'Inception',                    2010, 148, 'Christopher Nolan',    1,0,0,0,1,0,0,0),
(22, 'Interstellar',                 2014, 169, 'Christopher Nolan',    0,0,1,0,1,0,0,0),
(23, 'The Matrix',                   1999, 136, 'Lana Wachowski',       1,0,0,0,1,0,0,0),
(24, 'Blade Runner 2049',            2017, 164, 'Denis Villeneuve',     0,0,1,0,1,0,0,0),
(25, 'Dune',                         2021, 155, 'Denis Villeneuve',     1,0,1,0,1,0,0,0),
(26, 'Titanic',                      1997, 195, 'James Cameron',        0,0,1,0,0,1,0,0),
(27, 'The Notebook',                 2004, 123, 'Nick Cassavetes',      0,0,1,0,0,1,0,0),
(28, 'La La Land',                   2016, 128, 'Damien Chazelle',      0,1,1,0,0,1,0,0),
(29, 'Pride & Prejudice',            2005, 129, 'Joe Wright',           0,0,1,0,0,1,0,0),
(30, 'Crazy Rich Asians',            2018, 120, 'Jon M. Chu',           0,1,0,0,0,1,0,0),
(31, 'Toy Story',                    1995,  81, 'John Lasseter',        0,1,0,0,0,0,1,0),
(32, 'The Lion King',                1994,  88, 'Roger Allers',         0,0,1,0,0,0,1,0),
(33, 'Spirited Away',                2001, 125, 'Hayao Miyazaki',       0,0,0,0,0,0,1,0),
(34, 'Coco',                         2017, 105, 'Lee Unkrich',          0,1,0,0,0,0,1,0),
(35, 'Spider-Man: Into the Spider-Verse', 2018, 117, 'Bob Persichetti', 1,1,0,0,1,0,1,0),
(36, 'Free Solo',                    2018, 100, 'Jimmy Chin',           0,0,0,0,0,0,0,1),
(37, 'My Octopus Teacher',           2020,  85, 'Pippa Ehrlich',        0,0,0,0,0,0,0,1),
(38, 'Won''t You Be My Neighbor?',   2018,  94, 'Morgan Neville',       0,0,0,0,0,0,0,1),
(39, 'Planet Earth II',              2016, 300, 'Chadden Hunter',       0,0,0,0,0,0,0,1),
(40, 'The Social Dilemma',           2020,  94, 'Jeff Orlowski',        0,0,0,0,0,0,0,1);

/* ---------- Usuarios ficticios (300) con género favorito oculto ---------- */
CREATE TABLE #Usuarios (
    id_usuario INT, edad INT, pais VARCHAR(30), tipo_suscripcion VARCHAR(20), genero_fav INT,
    rp INT, rs INT
);

;WITH n AS (
    SELECT 1 AS i
    UNION ALL
    SELECT i + 1 FROM n WHERE i < 300
)
INSERT INTO #Usuarios (id_usuario, edad, genero_fav, rp, rs)
SELECT i,
       14 + ABS(CHECKSUM(NEWID())) % 51,
       ABS(CHECKSUM(NEWID())) % 8 + 1,     -- 1=acc 2=com 3=dra 4=ter 5=sf 6=rom 7=ani 8=doc
       ABS(CHECKSUM(NEWID())) % 8,         -- índice de país (0 a 7)
       ABS(CHECKSUM(NEWID())) % 3          -- índice de suscripción (0 a 2)
FROM n
OPTION (MAXRECURSION 0);

-- Ahora que los números ya están guardados, se asignan los textos
UPDATE #Usuarios
SET pais = CHOOSE(rp + 1, 'Peru','Mexico','Colombia','Argentina','Chile','Espana','Brasil','Estados Unidos'),
    tipo_suscripcion = CHOOSE(rs + 1, 'Basico','Estandar','Premium');

/* ---------- Cruce usuario x película con números aleatorios ---------- */
SELECT u.id_usuario, u.edad, u.pais, u.tipo_suscripcion, u.genero_fav,
       p.id_pelicula, p.titulo, p.anio, p.duracion_min, p.director,
       p.acc, p.com, p.dra, p.ter, p.sf, p.rom, p.ani, p.doc,
       CASE u.genero_fav
            WHEN 1 THEN p.acc WHEN 2 THEN p.com WHEN 3 THEN p.dra WHEN 4 THEN p.ter
            WHEN 5 THEN p.sf  WHEN 6 THEN p.rom WHEN 7 THEN p.ani ELSE p.doc
       END AS coincide,
       ABS(CHECKSUM(NEWID())) % 100 AS r1,   -- ¿la vio?
       ABS(CHECKSUM(NEWID())) % 3   AS r2,   -- ruido en la calificación
       ABS(CHECKSUM(NEWID())) % 100 AS r3,   -- porcentaje visto
       ABS(CHECKSUM(NEWID())) % 365 AS r4,   -- fecha
       ABS(CHECKSUM(NEWID())) % 4   AS r5,   -- dispositivo
       ABS(CHECKSUM(NEWID())) % 100 AS r6    -- origen
INTO #Cruce
FROM #Usuarios u CROSS JOIN #Peliculas p;

/* ---------- Tabla final: más probabilidad de ver lo que coincide con su gusto ---------- */
INSERT INTO dbo.Interacciones
    (id_usuario, edad, pais, tipo_suscripcion, id_pelicula, titulo, anio, duracion_min, director,
     es_accion, es_comedia, es_drama, es_terror, es_ciencia_ficcion, es_romance, es_animacion, es_documental,
     calificacion, minutos_vistos, completada, dispositivo, origen_recomendacion, fecha_visualizacion)
SELECT id_usuario, edad, pais, tipo_suscripcion, id_pelicula, titulo, anio, duracion_min, director,
       acc, com, dra, ter, sf, rom, ani, doc,
       -- calificación: NULL si abandonó (<40% visto)
       CASE WHEN pct < 40 THEN NULL
            ELSE CASE WHEN (3 + coincide + (r2 - 1)) > 5 THEN 5
                      WHEN (3 + coincide + (r2 - 1)) < 1 THEN 1
                      ELSE (3 + coincide + (r2 - 1)) END
       END,
       duracion_min * pct / 100,
       CASE WHEN pct >= 90 THEN 1 ELSE 0 END,
       CHOOSE(r5 + 1, 'Smart TV', 'Celular', 'Laptop', 'Tablet'),
       CASE WHEN r6 < 50 THEN 'Ranking general'
            WHEN r6 < 80 THEN 'Busqueda manual'
            ELSE 'Categoria genero' END,
       DATEADD(DAY, -r4, CAST(GETDATE() AS DATE))
FROM (
    SELECT *,
           CASE WHEN coincide = 1 THEN 60 + r3 * 40 / 100    -- si coincide, ve entre 60% y 100%
                ELSE 5 + r3 * 95 / 100 END AS pct            -- si no, entre 5% y 100%
    FROM #Cruce
    WHERE r1 < CASE WHEN coincide = 1 THEN 55 ELSE 15 END    -- 55% vs 15% de probabilidad de verla
) x;

DROP TABLE #Cruce;
DROP TABLE #Usuarios;
DROP TABLE #Peliculas;

/* ---------- Verificación ---------- */
SELECT COUNT(*) AS total_filas,
       COUNT(DISTINCT id_usuario)  AS usuarios,
       COUNT(DISTINCT id_pelicula) AS peliculas,
       AVG(CAST(calificacion AS FLOAT)) AS calificacion_promedio
FROM dbo.Interacciones;
