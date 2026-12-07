# Compile Gen.java against the kafka-clients that ship in apache/kafka, run it on the same JRE image.
FROM apache/kafka:4.2.2 AS kafka
FROM eclipse-temurin:17-jdk AS build
COPY --from=kafka /opt/kafka/libs /kafka-libs
COPY Gen.java /src/Gen.java
RUN javac --release 17 -cp "/kafka-libs/*" -d /out /src/Gen.java

FROM apache/kafka:4.2.2
COPY --from=build /out /gen
ENTRYPOINT ["java", "-Xmx128m", "-cp", "/gen:/opt/kafka/libs/*", "Gen"]
