package io.brix.enterprise.app.tenant.e2e;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.EmbeddedKafkaKraftBroker;
import org.springframework.test.context.DynamicPropertyRegistry;

/**
 * What the test runs against: its own PostgreSQL schema in the throwaway database of {@code BRIX_P0_POSTGRES_URL} and an
 * embedded Kafka broker with its own topic prefix. Nothing is shared between runs.
 */
final class TenantInfrastructure {

    private final String run = Long.toHexString(System.nanoTime() & 0xffffffL);
    private final String schema = "tenant_e2e_" + run;
    private final String topics = "tenant-e2e-" + run + "-";
    private EmbeddedKafkaBroker kafka;

    String schema() {
        return schema;
    }

    void start() throws SQLException {
        execute("CREATE SCHEMA " + schema);
        kafka = new EmbeddedKafkaKraftBroker(1, 3).brokerProperties(Map.of(
            "auto.create.topics.enable", "false",
            "group.initial.rebalance.delay.ms", "0"));
        kafka.afterPropertiesSet();
    }

    void stop() throws SQLException {
        if (kafka != null) {
            kafka.destroy();
        }
        execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
    }

    void register(DynamicPropertyRegistry registry) {
        String url = System.getenv("BRIX_P0_POSTGRES_URL");
        registry.add("spring.datasource.url", () -> url + (url.contains("?") ? "&" : "?") + "currentSchema=" + schema);
        registry.add("spring.datasource.username", () -> System.getenv("BRIX_P0_POSTGRES_USER"));
        registry.add("spring.datasource.password", () -> System.getenv("BRIX_P0_POSTGRES_PASSWORD"));
        registry.add("brix.infra.kafka.bootstrap-servers", () -> kafka.getBrokersAsString());
        registry.add("brix.infra.kafka.topic-prefix", () -> topics);
    }

    /** Opens a consumer at the start of an event's topic. */
    KafkaConsumer<String, String> eventsFromTheStart(String eventType) {
        KafkaConsumer<String, String> consumer = new KafkaConsumer<>(Map.of(
            ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBrokersAsString(),
            ConsumerConfig.GROUP_ID_CONFIG, "tenant-e2e-reader-" + UUID.randomUUID(),
            ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
            ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
            ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class));
        consumer.subscribe(List.of(topics + "brix.event." + eventType));
        return consumer;
    }

    static void poll(KafkaConsumer<String, String> consumer, List<String> values) {
        for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(500))) {
            values.add(record.value());
        }
    }

    private static void execute(String sql) throws SQLException {
        try (Connection connection = DriverManager.getConnection(System.getenv("BRIX_P0_POSTGRES_URL"),
                System.getenv("BRIX_P0_POSTGRES_USER"), System.getenv("BRIX_P0_POSTGRES_PASSWORD"));
                Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }
}
