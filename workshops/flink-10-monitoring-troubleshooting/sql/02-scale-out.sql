-- Lab 10, krok 3: rovnaký job, ale paralelizmus 4 (škálovanie do šírky)
SET 'parallelism.default' = '4';
SET 'pipeline.name' = 'lab10-scaled';

CREATE TABLE IF NOT EXISTS heavy_out (
  customer_id INT,
  cnt         BIGINT,
  h           STRING
) WITH ('connector' = 'blackhole');

INSERT INTO heavy_out
SELECT customer_id,
       cnt,
       -- zámerne drahé: regulárny výraz s kvadratickým backtrackingom pre každý záznam
       REGEXP_REPLACE(REPEAT(IF(cnt > 0, 'a', 'b'), 1100), 'a*b', 'x') AS h
FROM (
  SELECT customer_id, COUNT(*) AS cnt
  FROM orders
  GROUP BY customer_id
);
