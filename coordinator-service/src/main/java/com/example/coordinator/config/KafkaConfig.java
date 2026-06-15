package com.example.coordinator.config;

import java.util.HashMap;
import java.util.Map;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.kafka.test.EmbeddedKafkaBroker;

@Configuration
public class KafkaConfig {

    @Bean
    public EmbeddedKafkaBroker embeddedKafkaBroker() {
        // Khởi động Broker Kafka nhúng (lớp cụ thể ZK) chạy ở port 9092
        EmbeddedKafkaBroker broker = new org.springframework.kafka.test.EmbeddedKafkaZKBroker(1, true, "transfer-requests", "transfer-events");
        broker.kafkaPorts(9092);
        try {
            broker.afterPropertiesSet();
        } catch (Exception e) {
            throw new RuntimeException("Không thể khởi động Kafka nhúng!", e);
        }
        System.out.println(">>> Đã khởi động thành công Embedded Kafka Broker trên địa chỉ: " + broker.getBrokersAsString());
        return broker;
    }

    @Bean
    public ProducerFactory<String, Object> producerFactory(EmbeddedKafkaBroker broker) {
        Map<String, Object> configProps = new HashMap<>();
        configProps.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, broker.getBrokersAsString());
        configProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        configProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);
        return new DefaultKafkaProducerFactory<>(configProps);
    }

    @Bean
    public KafkaTemplate<String, Object> kafkaTemplate(ProducerFactory<String, Object> producerFactory) {
        return new KafkaTemplate<>(producerFactory);
    }
}
