-- flink-base: tables for the lab topics. The SQL Client uses an in-memory catalog,
-- so every session loads this file with -i (bin/flink-sql does it for you).
SET 'sql-client.execution.result-mode' = 'tableau';

CREATE TABLE orders (
  order_id    BIGINT,
  customer_id INT,
  product     STRING,
  amount      DECIMAL(10,2),
  ts          TIMESTAMP(3),
  kafka_partition INT    METADATA FROM 'partition' VIRTUAL,
  kafka_offset    BIGINT METADATA FROM 'offset'    VIRTUAL,
  WATERMARK FOR ts AS ts - INTERVAL '5' SECOND
) WITH (
  'connector' = 'kafka',
  'topic' = 'orders',
  'properties.bootstrap.servers' = 'kafka:9092',
  'properties.group.id' = 'flink-base-orders',
  'scan.startup.mode' = 'earliest-offset',
  'format' = 'json'
);

CREATE TABLE sensors (
  sensor_id   STRING,
  location    STRING,
  temperature DOUBLE,
  humidity    DOUBLE,
  ts          TIMESTAMP(3),
  kafka_partition INT    METADATA FROM 'partition' VIRTUAL,
  kafka_offset    BIGINT METADATA FROM 'offset'    VIRTUAL,
  WATERMARK FOR ts AS ts - INTERVAL '5' SECOND
) WITH (
  'connector' = 'kafka',
  'topic' = 'sensors',
  'properties.bootstrap.servers' = 'kafka:9092',
  'properties.group.id' = 'flink-base-sensors',
  'scan.startup.mode' = 'earliest-offset',
  'format' = 'json'
);

CREATE TABLE clicks (
  user_id STRING,
  page    STRING,
  action  STRING,
  ts      TIMESTAMP(3),
  kafka_partition INT    METADATA FROM 'partition' VIRTUAL,
  kafka_offset    BIGINT METADATA FROM 'offset'    VIRTUAL,
  WATERMARK FOR ts AS ts - INTERVAL '5' SECOND
) WITH (
  'connector' = 'kafka',
  'topic' = 'clicks',
  'properties.bootstrap.servers' = 'kafka:9092',
  'properties.group.id' = 'flink-base-clicks',
  'scan.startup.mode' = 'earliest-offset',
  'format' = 'json'
);

-- mock people (gen start users / gen start customers)
CREATE TABLE users (
  user_id STRING,
  name    STRING,
  email   STRING,
  country STRING,
  ts      TIMESTAMP(3),
  WATERMARK FOR ts AS ts - INTERVAL '5' SECOND
) WITH (
  'connector' = 'kafka',
  'topic' = 'users',
  'properties.bootstrap.servers' = 'kafka:9092',
  'properties.group.id' = 'flink-base-users',
  'scan.startup.mode' = 'earliest-offset',
  'format' = 'json'
);

-- customers = latest value per customer_id (compacted topic, upsert-kafka reads it as a changelog)
CREATE TABLE customers (
  customer_id INT,
  name        STRING,
  email       STRING,
  country     STRING,
  city        STRING,
  tier        STRING,
  ts          TIMESTAMP(3),
  PRIMARY KEY (customer_id) NOT ENFORCED
) WITH (
  'connector' = 'upsert-kafka',
  'topic' = 'customers',
  'properties.bootstrap.servers' = 'kafka:9092',
  'key.format' = 'json',
  'value.format' = 'json'
);

-- payments for orders (gen start orders --payments-pct 90): 1–30 s after the order
CREATE TABLE payments (
  payment_id BIGINT,
  order_id   BIGINT,
  amount     DECIMAL(10,2),
  `method`   STRING,
  ts         TIMESTAMP(3),
  WATERMARK FOR ts AS ts - INTERVAL '5' SECOND
) WITH (
  'connector' = 'kafka',
  'topic' = 'payments',
  'properties.bootstrap.servers' = 'kafka:9092',
  'properties.group.id' = 'flink-base-payments',
  'scan.startup.mode' = 'earliest-offset',
  'format' = 'json'
);
