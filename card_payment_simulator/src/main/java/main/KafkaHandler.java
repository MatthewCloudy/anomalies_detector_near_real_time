package main;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.bson.Document;

import java.time.Duration;
import java.util.*;

public class KafkaHandler { // hardcoded, treat as an extension of Main
    private final KafkaProducer<String, String> producer;
    private final KafkaConsumer<String, String> consumer;

    private final ArrayDeque<String> pendingCommands = new ArrayDeque<>(List.of(new String[]{"aaa"})); // TODO empty later

    private KafkaProducer<String, String> createProducer() {
        Properties producerProps = new Properties();
        producerProps.put("bootstrap.servers", System.getenv().getOrDefault("KAFKA", "localhost:9092"));
        producerProps.put("key.serializer",   "org.apache.kafka.common.serialization.StringSerializer");
        producerProps.put("value.serializer", "org.apache.kafka.common.serialization.StringSerializer");
        return new KafkaProducer<>(producerProps);
    }

    private KafkaConsumer<String, String> createConsumer() {
        Properties consumerProps = new Properties();
        consumerProps.put("bootstrap.servers",  System.getenv().getOrDefault("KAFKA", "localhost:9092"));
        consumerProps.put("group.id",           "psd");
        consumerProps.put("auto.offset.reset",  "earliest");
        consumerProps.put("key.deserializer",   "org.apache.kafka.common.serialization.StringDeserializer");
        consumerProps.put("value.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");
        KafkaConsumer<String, String> consumer = new KafkaConsumer<>(consumerProps);
        consumer.subscribe(Collections.singletonList("psd_generator"));
        return consumer;
    }

    public KafkaHandler() {
        this.producer = createProducer();
        this.consumer = createConsumer();
    }

    public String pollCommand() {
        while (true) {
            if (!pendingCommands.isEmpty()) { return pendingCommands.poll(); }

            ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(1000));
            for (ConsumerRecord<String, String> record : records) {
                pendingCommands.add(record.value().trim());
            }
        }
    }

    public void sendPayments(ArrayList<Document> payments) {
        for (Document payment : payments) {
            String json = payment.toJson();
            producer.send(new ProducerRecord<>("psd_visualizer", json));
            producer.send(new ProducerRecord<>("psd_analyzer", json));
        }
    }

    public void close() {
        producer.flush();
        producer.close();
        consumer.close();
    }
}
