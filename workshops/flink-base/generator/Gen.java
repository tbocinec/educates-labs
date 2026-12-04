import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Properties;
import java.util.Random;

/**
 * Lab data generator. Run through bin/gen, e.g.   gen start orders --rate 10 --late-pct 20 --max-late-ms 30000
 *
 * Scenarios (topic = scenario name):
 *   orders   {"order_id","customer_id","product","amount","ts"}            key = customer_id
 *   sensors  {"sensor_id","location","temperature","humidity","ts"}        key = sensor_id
 *   clicks   {"user_id","page","action","ts"}                              key = user_id   (users have sessions with gaps)
 *
 * Tip: --keys 1 sends everything to ONE partition → the other partitions stay idle (watermark / idleness lab).
 *
 * Options:
 *   --rate N         events per second (default 5)
 *   --keys N         number of customers / sensors / users (default 5 / 5 / 20)
 *   --late-pct P     % of events that get an OLDER event time (out-of-order / late data), default 0
 *   --max-late-ms M  how old those late events can be (default 20000)
 *   --max-events N   stop after N events (default: run until stopped)
 *
 * The event time "ts" is written as 'yyyy-MM-dd HH:mm:ss.SSS' (UTC) = Flink's default JSON TIMESTAMP(3) format.
 */
public class Gen {
    static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS").withZone(ZoneOffset.UTC);
    static final String[] PRODUCTS = {"laptop", "phone", "monitor", "keyboard", "headset", "dock"};
    static final String[] LOCATIONS = {"basement", "bathroom", "kitchen", "bedroom", "living-room", "garage"};
    static final String[] PAGES = {"/home", "/search", "/product/42", "/product/7", "/cart", "/checkout"};
    static final String[] ACTIONS = {"view", "view", "view", "click", "add_to_cart"};

    public static void main(String[] a) throws Exception {
        if (a.length == 0) { System.err.println("usage: Gen <orders|sensors|clicks> [--rate N] [--keys N] [--late-pct P] [--max-late-ms M] [--max-events N]"); System.exit(2); }
        String scenario = a[0];
        double rate = 5; int keys = scenario.equals("clicks") ? 20 : 5; int latePct = 0; long maxLate = 20_000; long maxEvents = Long.MAX_VALUE;
        for (int i = 1; i < a.length; i += 2) {
            String v = a[i + 1];
            switch (a[i]) {
                case "--rate" -> rate = Double.parseDouble(v);
                case "--keys" -> keys = Integer.parseInt(v);
                case "--late-pct" -> latePct = Integer.parseInt(v);
                case "--max-late-ms" -> maxLate = Long.parseLong(v);
                case "--max-events" -> maxEvents = Long.parseLong(v);
                default -> { System.err.println("unknown option " + a[i]); System.exit(2); }
            }
        }
        Properties p = new Properties();
        p.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, System.getenv().getOrDefault("BOOTSTRAP", "kafka:9092"));
        p.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        p.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        p.put(ProducerConfig.LINGER_MS_CONFIG, "20");
        Random rnd = new Random();
        double[] temp = new double[keys + 1], hum = new double[keys + 1];
        long[] nextActive = new long[keys + 1];
        for (int k = 0; k <= keys; k++) { temp[k] = 18 + rnd.nextDouble() * 6; hum[k] = 45 + rnd.nextDouble() * 15; }

        System.out.printf("generator '%s': rate=%.1f/s keys=%d late=%d%% (up to %d ms) → topic %s%n", scenario, rate, keys, latePct, maxLate, scenario);
        long sent = 0, orderId = System.currentTimeMillis() % 1_000_000 * 1000;
        double due = 0; long last = System.nanoTime();
        try (KafkaProducer<String, String> producer = new KafkaProducer<>(p)) {
            while (sent < maxEvents) {
                long now = System.nanoTime();
                due += (now - last) / 1e9 * rate; last = now;
                while (due >= 1 && sent < maxEvents) {
                    due -= 1;
                    long nowMs = System.currentTimeMillis();
                    long eventMs = (latePct > 0 && rnd.nextInt(100) < latePct) ? nowMs - (long) (rnd.nextDouble() * maxLate) : nowMs;
                    String ts = TS.format(Instant.ofEpochMilli(eventMs));
                    String key, value;
                    int k = 1 + rnd.nextInt(keys);
                    switch (scenario) {
                        case "orders" -> {
                            key = String.valueOf(k);
                            double amount = Math.round((5 + rnd.nextDouble() * 495) * 100) / 100.0;
                            value = String.format(Locale.ROOT, "{\"order_id\":%d,\"customer_id\":%d,\"product\":\"%s\",\"amount\":%.2f,\"ts\":\"%s\"}",
                                    ++orderId, k, PRODUCTS[rnd.nextInt(PRODUCTS.length)], amount, ts);
                        }
                        case "sensors" -> {
                            temp[k] += rnd.nextGaussian() * 0.3; hum[k] += rnd.nextGaussian() * 1.2;
                            if (rnd.nextInt(100) == 0) hum[k] += 15;                // occasional humidity spike
                            hum[k] = Math.max(25, Math.min(98, hum[k]));
                            temp[k] = Math.max(10, Math.min(35, temp[k]));
                            key = String.format("sensor-%02d", k);
                            value = String.format(Locale.ROOT, "{\"sensor_id\":\"%s\",\"location\":\"%s\",\"temperature\":%.1f,\"humidity\":%.1f,\"ts\":\"%s\"}",
                                    key, LOCATIONS[k % LOCATIONS.length], temp[k], hum[k], ts);
                        }
                        case "clicks" -> {
                            // a user is silent for 30-90 s after ~1 in 8 clicks → natural session boundaries
                            int tries = 0;
                            while (nextActive[k] > nowMs && tries++ < keys) k = 1 + rnd.nextInt(keys);
                            if (nextActive[k] > nowMs) continue;
                            if (rnd.nextInt(8) == 0) nextActive[k] = nowMs + 30_000 + rnd.nextInt(60_000);
                            key = "user-" + k;
                            value = String.format(Locale.ROOT, "{\"user_id\":\"%s\",\"page\":\"%s\",\"action\":\"%s\",\"ts\":\"%s\"}",
                                    key, PAGES[rnd.nextInt(PAGES.length)], ACTIONS[rnd.nextInt(ACTIONS.length)], ts);
                        }
                        default -> { System.err.println("unknown scenario " + scenario); System.exit(2); return; }
                    }
                    producer.send(new ProducerRecord<>(scenario, key, value));
                    if (++sent % 100 == 0) System.out.println("sent " + sent + " events, last: " + value);
                }
                Thread.sleep(20);
            }
        }
        System.out.println("done, sent " + sent);
    }
}
