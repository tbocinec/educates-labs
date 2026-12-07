-- Lab 10, krok 1: job so zámerne pomalým operátorom ZA zoskupením.
-- Zdroj (Kafka) je rýchly, agregácia + drahý výpočet je pomalé miesto → zdroj dostane backpressure.
SET 'pipeline.name' = 'lab10-slow-consumer';

CREATE TABLE IF NOT EXISTS heavy_out (
  customer_id INT,
  cnt         BIGINT,
  h           STRING
) WITH ('connector' = 'blackhole');

INSERT INTO heavy_out
SELECT customer_id,
       cnt,
       -- zámerne drahé: regulárny výraz s polynomiálnym backtrackingom pre každý záznam
       REGEXP_REPLACE(REPEAT(IF(cnt > 0, 'a', 'b'), 1100), 'a*b', 'x') AS h
FROM (
  SELECT customer_id, COUNT(*) AS cnt
  FROM orders
  GROUP BY customer_id
);
