/* ============================================================
   StreamFlix - Tabla Encuestas + 120 respuestas de DEMOSTRACIÓN
   Las respuestas son FICTICIAS (columna origen = 'demo') y sirven
   solo para probar la página de resultados.
   Para borrarlas:  DELETE FROM dbo.Encuestas WHERE origen = 'demo';
   ============================================================ */

IF OBJECT_ID('tempdb..#t') IS NOT NULL DROP TABLE #t;

IF OBJECT_ID('dbo.Encuestas', 'U') IS NULL
CREATE TABLE dbo.Encuestas (
    id INT IDENTITY(1,1) PRIMARY KEY,
    fecha DATETIME NOT NULL DEFAULT GETDATE(),
    id_usuario INT NULL,
    sistema VARCHAR(20) NOT NULL CHECK (sistema IN ('Actual','Propuesto')),
    p1_relevancia TINYINT NOT NULL CHECK (p1_relevancia BETWEEN 1 AND 5),
    p2_descubrimiento TINYINT NOT NULL CHECK (p2_descubrimiento BETWEEN 1 AND 5),
    p3_rapidez TINYINT NOT NULL CHECK (p3_rapidez BETWEEN 1 AND 5),
    p4_variedad TINYINT NOT NULL CHECK (p4_variedad BETWEEN 1 AND 5),
    p5_confianza TINYINT NOT NULL CHECK (p5_confianza BETWEEN 1 AND 5),
    p6_satisfaccion TINYINT NOT NULL CHECK (p6_satisfaccion BETWEEN 1 AND 5),
    p7_recomendaria TINYINT NOT NULL CHECK (p7_recomendaria BETWEEN 0 AND 10),
    minutos_elegir INT NULL CHECK (minutos_elegir BETWEEN 0 AND 240),
    comentario NVARCHAR(500) NULL,
    origen VARCHAR(10) NOT NULL DEFAULT 'real'
);

DELETE FROM dbo.Encuestas WHERE origen = 'demo';

/* 1) Números aleatorios guardados primero (para que no se vuelvan a evaluar) */
;WITH n AS (
    SELECT 1 AS i UNION ALL SELECT i + 1 FROM n WHERE i < 120
)
SELECT i,
       CASE WHEN i <= 60 THEN 'Actual' ELSE 'Propuesto' END AS sistema,
       (ABS(CHECKSUM(NEWID())) % 1000) / 1000.0 * 2.4 - 1.2 AS z,   -- ánimo general del usuario
       (ABS(CHECKSUM(NEWID())) % 1000) / 1000.0 * 1.6 - 0.8 AS e1,
       (ABS(CHECKSUM(NEWID())) % 1000) / 1000.0 * 1.6 - 0.8 AS e2,
       (ABS(CHECKSUM(NEWID())) % 1000) / 1000.0 * 1.6 - 0.8 AS e3,
       (ABS(CHECKSUM(NEWID())) % 1000) / 1000.0 * 1.6 - 0.8 AS e4,
       (ABS(CHECKSUM(NEWID())) % 1000) / 1000.0 * 1.6 - 0.8 AS e5,
       (ABS(CHECKSUM(NEWID())) % 1000) / 1000.0 * 1.6 - 0.8 AS e6,
       (ABS(CHECKSUM(NEWID())) % 1000) / 1000.0 * 2.0 - 1.0 AS e7,
       (ABS(CHECKSUM(NEWID())) % 1000) / 1000.0 * 6.0 - 3.0 AS e8,
       ABS(CHECKSUM(NEWID())) % 10 AS c
INTO #t
FROM n
OPTION (MAXRECURSION 0);

/* 2) Respuestas: el sistema propuesto tiene medias más altas (simulación) */
INSERT INTO dbo.Encuestas
    (sistema, p1_relevancia, p2_descubrimiento, p3_rapidez, p4_variedad, p5_confianza, p6_satisfaccion,
     p7_recomendaria, minutos_elegir, comentario, origen)
SELECT sistema,
       CASE WHEN r1 < 1 THEN 1 WHEN r1 > 5 THEN 5 ELSE r1 END,
       CASE WHEN r2 < 1 THEN 1 WHEN r2 > 5 THEN 5 ELSE r2 END,
       CASE WHEN r3 < 1 THEN 1 WHEN r3 > 5 THEN 5 ELSE r3 END,
       CASE WHEN r4 < 1 THEN 1 WHEN r4 > 5 THEN 5 ELSE r4 END,
       CASE WHEN r5 < 1 THEN 1 WHEN r5 > 5 THEN 5 ELSE r5 END,
       CASE WHEN r6 < 1 THEN 1 WHEN r6 > 5 THEN 5 ELSE r6 END,
       CASE WHEN r7 < 0 THEN 0 WHEN r7 > 10 THEN 10 ELSE r7 END,
       CASE WHEN r8 < 1 THEN 1 WHEN r8 > 60 THEN 60 ELSE r8 END,
       CASE WHEN c = 0 THEN N'Me gustaría ver más estrenos.'
            WHEN c = 1 AND sistema = 'Actual' THEN N'Siempre me muestra lo mismo que ve todo el mundo.'
            WHEN c = 2 AND sistema = 'Propuesto' THEN N'Las sugerencias se parecen a lo que suelo ver.'
            WHEN c = 3 THEN N'Más variedad de géneros, por favor.'
            ELSE NULL END,
       'demo'
FROM (
    SELECT sistema, c,
           CAST(ROUND(CASE WHEN sistema = 'Actual' THEN 3.0 ELSE 3.9 END + z + e1, 0) AS INT) AS r1,
           CAST(ROUND(CASE WHEN sistema = 'Actual' THEN 2.7 ELSE 3.7 END + z + e2, 0) AS INT) AS r2,
           CAST(ROUND(CASE WHEN sistema = 'Actual' THEN 3.1 ELSE 3.9 END + z + e3, 0) AS INT) AS r3,
           CAST(ROUND(CASE WHEN sistema = 'Actual' THEN 3.2 ELSE 3.6 END + z + e4, 0) AS INT) AS r4,
           CAST(ROUND(CASE WHEN sistema = 'Actual' THEN 3.0 ELSE 3.8 END + z + e5, 0) AS INT) AS r5,
           CAST(ROUND(CASE WHEN sistema = 'Actual' THEN 3.0 ELSE 3.9 END + z + e6, 0) AS INT) AS r6,
           CAST(ROUND(CASE WHEN sistema = 'Actual' THEN 5.8 ELSE 7.6 END + 2.0 * z + e7 * 1.5, 0) AS INT) AS r7,
           CAST(ROUND(CASE WHEN sistema = 'Actual' THEN 14.0 ELSE 8.0 END - 4.0 * z + e8, 0) AS INT) AS r8
    FROM #t
) x;

DROP TABLE #t;

SELECT sistema, COUNT(*) AS respuestas,
       AVG(CAST(p6_satisfaccion AS FLOAT)) AS satisfaccion_media,
       AVG(CAST(minutos_elegir AS FLOAT)) AS minutos_medios
FROM dbo.Encuestas
GROUP BY sistema;
