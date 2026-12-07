# Flink 2.3 lab image – connectors baked in (no JAR downloads at lab runtime)
#   Kafka:  flink-sql-connector-kafka 5.1.0-2.3
#   JDBC:   flink-connector-jdbc-core + -postgres 4.1.0-2.2 (newest release; no 2.3 build yet, tested on 2.3.0)
#           + PostgreSQL driver + openlineage-sql-java / openlineage-java (compile dependencies of jdbc-core:
#           ClassNotFoundException without them)
# Targets:  lab      = JobManager, TaskManager, SQL Client          (docker-compose: target: lab)
#           tableapi = the same + a JDK (javac) for Table API programs, built only on demand (bin/table-api)
ARG FLINK_IMAGE=flink:2.3.0-java17

FROM eclipse-temurin:17-jdk-jammy AS jdk

FROM ${FLINK_IMAGE} AS lab
ARG KAFKA_CONNECTOR_VERSION=5.1.0-2.3
ARG JDBC_CONNECTOR_VERSION=4.1.0-2.2
ARG POSTGRES_DRIVER_VERSION=42.7.15
ARG OPENLINEAGE_VERSION=1.32.0
ARG M2=https://repo1.maven.org/maven2
RUN cd /opt/flink/lib \
 && wget -q ${M2}/org/apache/flink/flink-sql-connector-kafka/${KAFKA_CONNECTOR_VERSION}/flink-sql-connector-kafka-${KAFKA_CONNECTOR_VERSION}.jar \
 && wget -q ${M2}/org/apache/flink/flink-connector-jdbc-core/${JDBC_CONNECTOR_VERSION}/flink-connector-jdbc-core-${JDBC_CONNECTOR_VERSION}.jar \
 && wget -q ${M2}/org/apache/flink/flink-connector-jdbc-postgres/${JDBC_CONNECTOR_VERSION}/flink-connector-jdbc-postgres-${JDBC_CONNECTOR_VERSION}.jar \
 && wget -q ${M2}/org/postgresql/postgresql/${POSTGRES_DRIVER_VERSION}/postgresql-${POSTGRES_DRIVER_VERSION}.jar \
 && wget -q ${M2}/io/openlineage/openlineage-sql-java/${OPENLINEAGE_VERSION}/openlineage-sql-java-${OPENLINEAGE_VERSION}.jar \
 && wget -q ${M2}/io/openlineage/openlineage-java/${OPENLINEAGE_VERSION}/openlineage-java-${OPENLINEAGE_VERSION}.jar \
 && chown flink:flink /opt/flink/lib/*.jar

FROM lab AS tableapi
COPY --from=jdk /opt/java/openjdk /opt/java/openjdk
