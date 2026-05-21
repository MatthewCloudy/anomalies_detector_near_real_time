package main;

import java.time.Duration;
import java.time.LocalDate;
import java.util.*;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;

import org.bson.Document;

public class Main {
    private static final ArrayDeque<String> pendingCommands = new ArrayDeque<>(List.of(new String[]{"aaa"})); // TODO remove later

    private static KafkaProducer<String, String> createProducer() {
        Properties producerProps = new Properties();
        producerProps.put("bootstrap.servers", System.getenv().getOrDefault("KAFKA", "localhost:9092"));
        producerProps.put("key.serializer",   "org.apache.kafka.common.serialization.StringSerializer");
        producerProps.put("value.serializer", "org.apache.kafka.common.serialization.StringSerializer");
        return new KafkaProducer<>(producerProps);
    }

    private static KafkaConsumer<String, String> createConsumer() {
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

    private static String pollOne(KafkaConsumer<String, String> consumer) {
        while (true) {
            if (!pendingCommands.isEmpty()) { return pendingCommands.poll(); }

            ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(1000));
            for (ConsumerRecord<String, String> record : records) {
                pendingCommands.add(record.value().trim());
            }
        }
    }

    static void main(String[] args) {
        KafkaProducer<String, String> producer = createProducer();
        KafkaConsumer<String, String> consumer = createConsumer();

        MongoClient client = MongoClients.create(System.getenv().getOrDefault("MONGODB", "mongodb://mongodb:password@psd_mongodb:27017"));
        MongoDatabase db = client.getDatabase("payments_db");
        MongoCollection<Document> payments = db.getCollection("payments");

        User[] users = new User[8000];
        for (int i = 0; i < users.length; i++) {
            if (i < 500)       { users[i] = new TravelingUser(); }
            else if (i < 1000) { users[i] = new BusinessUser(); }
            else               { users[i] = new StandardUser(); }
        }

        Payment.Executor executor = new Payment.Executor(10000);
        LocalDate date = LocalDate.now();

        String command;
        do {
            command = pollOne(consumer);

            for (User user : users) { executor.addPayments(user.pay(date)); }
            ArrayList<Document> documents = executor.executeAll();

            for (Document document : documents) {
                producer.send(new ProducerRecord<>("psd_visualizer", document.toJson()));
                producer.send(new ProducerRecord<>("psd_analyzer",   document.toJson()));
                payments.insertOne(document);
            }

            date = date.plusDays(1);
        } while (!"close".equalsIgnoreCase(command));

        producer.flush();
        producer.close();
        consumer.close();
        client.close();
        PaymentCard.unregisterAll();
    }
}

// TODO
// test stuff
// data might not always have timestamps in order
// load commands from kafka and inject FraudPayments
