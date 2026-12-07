-- Lab 10, krok 4: oprava skutočnej príčiny – drahý výraz je preč, paralelizmus ostáva 1.
SET 'pipeline.name' = 'lab10-fixed';

CREATE TABLE IF NOT EXISTS heavy_out (
  customer_id INT,
  cnt         BIGINT,
  h           STRING
) WITH ('connector' = 'blackhole');

INSERT INTO heavy_out
SELECT customer_id,
       cnt,
       CAST(cnt AS STRING) AS h
FROM (
  SELECT customer_id, COUNT(*) AS cnt
  FROM orders
  GROUP BY customer_id
);
