package training;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** POJO: public fields + public no-arg constructor => Flink serializes it with its efficient POJO serializer (not Kryo). */
public class SensorReading {
    public String sensor_id;
    public String location;
    public double temperature;
    public double humidity;
    public String ts; // "2026-12-06 22:04:01.319" – the format written by the lab generator

    public SensorReading() {}

    public long eventTimeMillis() {
        return LocalDateTime.parse(ts.replace(' ', 'T')).toInstant(ZoneOffset.UTC).toEpochMilli();
    }
}
