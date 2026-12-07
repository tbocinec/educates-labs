import org.apache.flink.table.api.*;
import org.apache.flink.types.Row;
import org.apache.flink.util.CloseableIterator;

import static org.apache.flink.table.api.Expressions.*;

/**
 * The same steps as in Flink SQL, written with the Table API (Java).
 * Run it with:  table-api OrdersTableApi.java
 */
public class OrdersTableApi {
    public static void main(String[] args) {
        TableEnvironment env = TableEnvironment.create(EnvironmentSettings.inStreamingMode());

        // 1) CREATE TABLE orders (...) WITH ('connector' = 'kafka', ...)   – as a TableDescriptor
        env.createTemporaryTable("orders", TableDescriptor.forConnector("kafka")
                .schema(Schema.newBuilder()
                        .column("order_id", DataTypes.BIGINT())
                        .column("customer_id", DataTypes.INT())
                        .column("product", DataTypes.STRING())
                        .column("amount", DataTypes.DECIMAL(10, 2))
                        .column("ts", DataTypes.TIMESTAMP(3))
                        .watermark("ts", "ts - INTERVAL '5' SECOND")
                        .build())
                .option("topic", "orders")
                .option("properties.bootstrap.servers", "kafka:9092")
                .option("properties.group.id", "table-api-orders")
                .option("scan.startup.mode", "earliest-offset")
                .format("json")
                .build());
        Table orders = env.from("orders");

        // 2) SELECT order_id, product, amount FROM orders WHERE amount > 400
        System.out.println("\n== 2) filter + projection ==");
        printFirst(orders.filter($("amount").isGreater(400))
                         .select($("order_id"), $("product"), $("amount")), 5);

        // 3) SELECT window_start, product, COUNT(*), SUM(amount)
        //    FROM TABLE(TUMBLE(TABLE orders, DESCRIPTOR(ts), INTERVAL '10' SECOND)) GROUP BY window_start, window_end, product
        Table perWindow = orders
                .window(Tumble.over(lit(10).seconds()).on($("ts")).as("w"))
                .groupBy($("w"), $("product"))
                .select($("w").start().as("window_start"), $("product"),
                        $("order_id").count().as("orders"), $("amount").sum().as("revenue"));

        // 4) EXPLAIN – the planner builds the same plan as for SQL
        System.out.println("\n== 4) explain ==");
        System.out.println(perWindow.explain());

        System.out.println("\n== 3) tumbling window, first 6 rows ==");
        printFirst(perWindow, 6);

        // 5) SQL and the Table API mix: a Table object can be used in SQL and the other way round
        env.createTemporaryView("per_window", perWindow);
        System.out.println("\n== 5) SQL over a Table API view ==");
        printFirst(env.sqlQuery("SELECT product, SUM(orders) AS orders FROM per_window GROUP BY product"), 8);
    }

    /** Print the first n result rows. A stream never ends, so we stop reading; close() cancels the job.
     *  (execute().print() would wait for the end of the stream – forever.) */
    static void printFirst(Table table, int n) {
        try (CloseableIterator<Row> rows = table.execute().collect()) {
            for (int i = 0; i < n && rows.hasNext(); i++) {
                System.out.println(rows.next());   // +I[...] = insert, -U/+U = update of an earlier row
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
