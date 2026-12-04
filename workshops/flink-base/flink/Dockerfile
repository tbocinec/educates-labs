# Flink 2.0 + Kafka SQL connector baked into the image (no JAR downloads at lab runtime)
FROM flink:2.0.2-java17
ARG KAFKA_CONNECTOR_VERSION=4.0.1-2.0
RUN wget -q -O /opt/flink/lib/flink-sql-connector-kafka-${KAFKA_CONNECTOR_VERSION}.jar \
      https://repo1.maven.org/maven2/org/apache/flink/flink-sql-connector-kafka/${KAFKA_CONNECTOR_VERSION}/flink-sql-connector-kafka-${KAFKA_CONNECTOR_VERSION}.jar \
 && chown flink:flink /opt/flink/lib/*.jar
