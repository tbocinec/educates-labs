package training;

import java.time.Duration;
import org.apache.flink.api.common.eventtime.WatermarkStrategy;
import org.apache.flink.api.common.functions.OpenContext;
import org.apache.flink.api.common.serialization.SimpleStringSchema;
import org.apache.flink.api.common.state.MapState;
import org.apache.flink.api.common.state.MapStateDescriptor;
import org.apache.flink.api.common.typeinfo.Types;
import org.apache.flink.connector.base.DeliveryGuarantee;
import org.apache.flink.connector.kafka.sink.KafkaRecordSerializationSchema;
import org.apache.flink.connector.kafka.sink.KafkaSink;
import org.apache.flink.connector.kafka.source.KafkaSource;
import org.apache.flink.connector.kafka.source.enumerator.initializer.OffsetsInitializer;
import org.apache.flink.formats.json.JsonDeserializationSchema;
import org.apache.flink.streaming.api.datastream.DataStream;
import org.apache.flink.streaming.api.datastream.SingleOutputStreamOperator;
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;
import org.apache.flink.streaming.api.functions.KeyedProcessFunction;
import org.apache.flink.util.Collector;
import org.apache.flink.util.OutputTag;

/**
 * "A window written by hand": counts readings per sensor in 10 s event-time buckets.
 * Late readings (their bucket has already been emitted) go to a side output.
 */
public class SensorBuckets {

    static final long BUCKET_MS = 10_000;
    static final OutputTag<String> LATE = new OutputTag<String>("late-readings") {};

    public static void main(String[] args) throws Exception {
        String brokers = args.length > 0 ? args[0] : "kafka:9092";

        StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();

        // 1. Source – Source API V2, with event time, 5 s of tolerated disorder and idle-partition handling
        KafkaSource<SensorReading> source = KafkaSource.<SensorReading>builder()
                .setBootstrapServers(brokers)
                .setTopics("sensors")
                .setGroupId("datastream-demo")
                .setStartingOffsets(OffsetsInitializer.latest())
                .setValueOnlyDeserializer(new JsonDeserializationSchema<>(SensorReading.class))
                .build();

        WatermarkStrategy<SensorReading> wm = WatermarkStrategy
                .<SensorReading>forBoundedOutOfOrderness(Duration.ofSeconds(5))
                .withTimestampAssigner((reading, previous) -> reading.eventTimeMillis())
                .withIdleness(Duration.ofSeconds(10));

        DataStream<SensorReading> readings = env.fromSource(source, wm, "sensors-source").uid("sensors-source");

        // 2. Transformation – keyBy (KeySelector only in 2.0) + a stateful ProcessFunction with timers
        SingleOutputStreamOperator<String> buckets = readings
                .keyBy(r -> r.sensor_id)
                .process(new BucketCounter())
                .name("bucket-counter")
                .uid("bucket-counter");

        // 3. Sinks – sinkTo (Sink V2); main output and side output go to different topics
        buckets.sinkTo(kafkaSink(brokers, "sensor-buckets")).uid("sink-buckets");
        buckets.getSideOutput(LATE).sinkTo(kafkaSink(brokers, "sensor-late")).uid("sink-late");

        // 4. Run
        env.execute("sensor-buckets");
    }

    static KafkaSink<String> kafkaSink(String brokers, String topic) {
        return KafkaSink.<String>builder()
                .setBootstrapServers(brokers)
                .setRecordSerializer(KafkaRecordSerializationSchema.builder()
                        .setTopic(topic)
                        .setValueSerializationSchema(new SimpleStringSchema())
                        .build())
                .setDeliveryGuarantee(DeliveryGuarantee.AT_LEAST_ONCE)
                .build();
    }

    /** Keyed state (MapState: bucket end -> count) + event-time timer per bucket. */
    static class BucketCounter extends KeyedProcessFunction<String, SensorReading, String> {

        private transient MapState<Long, Long> counts;

        @Override
        public void open(OpenContext openContext) {
            counts = getRuntimeContext().getMapState(
                    new MapStateDescriptor<>("counts", Types.LONG, Types.LONG));
        }

        @Override
        public void processElement(SensorReading r, Context ctx, Collector<String> out) throws Exception {
            long ts = ctx.timestamp();
            long bucketEnd = ts - (ts % BUCKET_MS) + BUCKET_MS;

            // the timer of this bucket has already fired -> the reading is late
            if (bucketEnd - 1 <= ctx.timerService().currentWatermark()) {
                ctx.output(LATE, r.sensor_id + " late reading ts=" + r.ts
                        + " watermark=" + ctx.timerService().currentWatermark());
                return;
            }

            Long current = counts.get(bucketEnd);
            counts.put(bucketEnd, current == null ? 1L : current + 1);
            // timers are deduplicated per key and timestamp – registering again is harmless
            ctx.timerService().registerEventTimeTimer(bucketEnd - 1);
        }

        @Override
        public void onTimer(long timestamp, OnTimerContext ctx, Collector<String> out) throws Exception {
            long bucketEnd = timestamp + 1;
            Long count = counts.get(bucketEnd);
            if (count != null) {
                out.collect(ctx.getCurrentKey() + " bucket_end=" + bucketEnd + " readings=" + count);
                counts.remove(bucketEnd);
            }
        }
    }
}
