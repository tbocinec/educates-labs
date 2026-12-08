import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.PriorityQueue;
import java.util.Properties;
import java.util.Random;

/**
 * Lab data generator (mock data, no external dependencies). Run through bin/gen, e.g.
 *   gen start orders --rate 10 --late-pct 20 --max-late-ms 30000
 *
 * Scenarios (topic = scenario name):
 *   orders     {"order_id","customer_id","product","amount","ts"}                  key = customer_id
 *              + with --payments-pct P: P % of orders get a payment 1–30 s later in topic "payments"
 *              {"payment_id","order_id","amount","method","ts"}                       key = order_id
 *   sensors    {"sensor_id","location","temperature","humidity","ts"}              key = sensor_id
 *   clicks     {"user_id","page","action","ts"}                                    key = user_id  (sessions with gaps)
 *   users      {"user_id","name","email","country","ts"}                           key = user_id
 *   customers  {"customer_id","name","email","country","city","tier","ts"}         key = {"customer_id":N} (JSON)
 *              first one record per customer (1..keys), then occasional changes (tier, city) at --rate
 *
 * Mock data is deterministic per key: customer 3 has the same name in "orders" joins, "customers" and "users".
 * Tip: --keys 1 sends everything to ONE partition → the other partitions stay idle (watermark / idleness lab).
 *
 * Options:
 *   --rate N         events per second (default 5; customers 0.2)
 *   --keys N         number of customers / sensors / users (default 5 / 5 / 20 / 20 / 5)
 *   --late-pct P     % of events that get an OLDER event time (out-of-order / late data), default 0
 *   --max-late-ms M  how old those late events can be (default 20000)
 *   --payments-pct P % of orders that are paid (topic "payments", 1–30 s after the order), default 0
 *   --bad-pct P      % of "orders" events with a broken field ("amount":"12,50" – a text, not a number), default 0
 *   --seed N         random seed → the same sequence of values on every run (time stamps still follow the clock)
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
    // mock people – small fixed lists, picked deterministically from the key
    static final String[] FIRST = {"Jana", "Peter", "Lucia", "Martin", "Eva", "Tomas", "Zuzana", "Michal", "Katarina", "Jakub",
            "Anna", "Marek", "Maria", "Lukas", "Simona", "Filip", "Petra", "Adam", "Monika", "David"};
    static final String[] LAST = {"Novak", "Horvath", "Kovac", "Varga", "Toth", "Nagy", "Balaz", "Molnar", "Szabo", "Lukac",
            "Kral", "Simko", "Polak", "Hudak", "Kollar"};
    static final String[][] PLACES = {{"SK", "Bratislava"}, {"SK", "Kosice"}, {"SK", "Zilina"}, {"CZ", "Praha"}, {"CZ", "Brno"},
            {"AT", "Wien"}, {"HU", "Budapest"}, {"PL", "Krakow"}, {"DE", "Berlin"}, {"SK", "Nitra"}};
    static final String[] TIERS = {"bronze", "silver", "gold"};

    static String first(int k) { return FIRST[(k * 7) % FIRST.length]; }
    static String last(int k)  { return LAST[(k * 11 + 3) % LAST.length]; }
    static String name(int k)  { return first(k) + " " + last(k); }
    static String email(int k) { return (first(k) + "." + last(k)).toLowerCase(Locale.ROOT) + k + "@example.com"; }

    public static void main(String[] a) throws Exception {
        if (a.length == 0) {
            System.err.println("usage: Gen <orders|sensors|clicks|users|customers> [--rate N] [--keys N] [--late-pct P] [--max-late-ms M] [--bad-pct P] [--payments-pct P] [--seed N] [--max-events N]");
            System.exit(2);
        }
        String scenario = a[0];
        double rate = scenario.equals("customers") ? 0.2 : 5;   // customers = a slowly changing dimension
        int keys = switch (scenario) { case "clicks", "users" -> 20; default -> 5; };
        int latePct = 0, badPct = 0, paymentsPct = 0; long maxLate = 20_000; long maxEvents = Long.MAX_VALUE; Long seed = null;
        for (int i = 1; i < a.length; i += 2) {
            if (i + 1 >= a.length) { System.err.println("missing value for " + a[i]); System.exit(2); }
            String v = a[i + 1];
            switch (a[i]) {
                case "--rate" -> rate = Double.parseDouble(v);
                case "--keys" -> keys = Integer.parseInt(v);
                case "--late-pct" -> latePct = Integer.parseInt(v);
                case "--max-late-ms" -> maxLate = Long.parseLong(v);
                case "--bad-pct" -> badPct = Integer.parseInt(v);
                case "--payments-pct" -> paymentsPct = Integer.parseInt(v);
                case "--seed" -> seed = Long.parseLong(v);
                case "--max-events" -> maxEvents = Long.parseLong(v);
                default -> { System.err.println("unknown option " + a[i]); System.exit(2); }
            }
        }
        Properties p = new Properties();
        p.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, System.getenv().getOrDefault("BOOTSTRAP", "kafka:9092"));
        p.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        p.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        p.put(ProducerConfig.LINGER_MS_CONFIG, "20");
        Random rnd = seed == null ? new Random() : new Random(seed);
        double[] temp = new double[keys + 1], hum = new double[keys + 1];
        long[] nextActive = new long[keys + 1];
        int[] tier = new int[keys + 1], place = new int[keys + 1];
        for (int k = 0; k <= keys; k++) {
            temp[k] = 18 + rnd.nextDouble() * 6; hum[k] = 45 + rnd.nextDouble() * 15;
            tier[k] = k % TIERS.length; place[k] = (k * 3) % PLACES.length;
        }

        System.out.printf("generator '%s': rate=%.1f/s keys=%d late=%d%% (up to %d ms) bad=%d%% seed=%s → topic %s%n",
                scenario, rate, keys, latePct, maxLate, badPct, seed == null ? "random" : seed, scenario);
        long sent = 0, orderId = (seed == null ? System.currentTimeMillis() % 1_000_000 : seed % 1_000_000) * 1000;
        PriorityQueue<Object[]> payments = new PriorityQueue<>((x, y) -> Long.compare((Long) x[0], (Long) y[0]));  // {dueMs, key, json}
        String[] METHODS = {"card", "card", "card", "bank_transfer", "wallet"};
        long paymentId = orderId;
        int nextNewCustomer = 1;                                // customers: emit every key once first
        double due = 0; long last = System.nanoTime();
        try (KafkaProducer<String, String> producer = new KafkaProducer<>(p)) {
            while (sent < maxEvents) {
                long now = System.nanoTime();
                due += (now - last) / 1e9 * rate; last = now;
                if (scenario.equals("customers") && nextNewCustomer <= keys) due = Math.max(due, 1);  // initial load fast
                while (!payments.isEmpty() && (Long) payments.peek()[0] <= System.currentTimeMillis()) {   // due payments
                    Object[] pay = payments.poll();
                    producer.send(new ProducerRecord<>("payments", (String) pay[1], (String) pay[2]));
                }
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
                            String amountJson = (badPct > 0 && rnd.nextInt(100) < badPct)
                                    ? "\"" + String.format(Locale.ROOT, "%.2f", amount).replace('.', ',') + "\""   // broken: text with a comma
                                    : String.format(Locale.ROOT, "%.2f", amount);
                            value = String.format(Locale.ROOT, "{\"order_id\":%d,\"customer_id\":%d,\"product\":\"%s\",\"amount\":%s,\"ts\":\"%s\"}",
                                    ++orderId, k, PRODUCTS[rnd.nextInt(PRODUCTS.length)], amountJson, ts);
                            if (paymentsPct > 0 && rnd.nextInt(100) < paymentsPct) {     // paid 1–30 s after the order
                                long payMs = nowMs + 1000 + rnd.nextInt(29_000);
                                payments.add(new Object[]{payMs, String.valueOf(orderId), String.format(Locale.ROOT,
                                        "{\"payment_id\":%d,\"order_id\":%d,\"amount\":%.2f,\"method\":\"%s\",\"ts\":\"%s\"}",
                                        ++paymentId, orderId, amount, METHODS[rnd.nextInt(METHODS.length)], TS.format(Instant.ofEpochMilli(payMs)))});
                            }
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
                        case "users" -> {
                            key = "user-" + k;
                            String[] pl = PLACES[place[k]];
                            value = String.format(Locale.ROOT, "{\"user_id\":\"%s\",\"name\":\"%s\",\"email\":\"%s\",\"country\":\"%s\",\"ts\":\"%s\"}",
                                    key, name(k), email(k), pl[0], ts);
                        }
                        case "customers" -> {
                            if (nextNewCustomer <= keys) {
                                k = nextNewCustomer++;                              // initial load: 1, 2, 3, …
                            } else if (rnd.nextInt(3) == 0) {
                                place[k] = rnd.nextInt(PLACES.length);              // the customer moved
                            } else {
                                tier[k] = rnd.nextInt(TIERS.length);                // new loyalty tier
                            }
                            key = "{\"customer_id\":" + k + "}";            // JSON key → upsert-kafka key.format json
                            String[] pl = PLACES[place[k]];
                            value = String.format(Locale.ROOT, "{\"customer_id\":%d,\"name\":\"%s\",\"email\":\"%s\",\"country\":\"%s\",\"city\":\"%s\",\"tier\":\"%s\",\"ts\":\"%s\"}",
                                    k, name(k), email(k), pl[0], pl[1], TIERS[tier[k]], ts);
                        }
                        default -> { System.err.println("unknown scenario " + scenario); System.exit(2); return; }
                    }
                    producer.send(new ProducerRecord<>(scenario, key, value));
                    if (++sent % 100 == 0 || scenario.equals("customers") || rate <= 2) System.out.println("sent " + sent + " events, last: " + value);
                }
                Thread.sleep(20);
            }
        }
        System.out.println("done, sent " + sent);
    }
}
