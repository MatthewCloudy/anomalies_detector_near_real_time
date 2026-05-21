package main;

import java.time.Duration;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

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

    private static User[] createSerializeUsers(MongoCollection<Document> userCollection) {
        User[] users = new User[8000];
        for (int i = 0; i < users.length; i++) {
            if (i < 500)       { users[i] = new TravelingUser(); }
            else if (i < 1000) { users[i] = new BusinessUser(); }
            else               { users[i] = new StandardUser(); }
        }

        userCollection.insertMany(Arrays.stream(users).map(User::serialize).collect(Collectors.toList()));
        return users;
    }

    private static User[] loadUsers(MongoCollection<Document> userCollection) {
        if (userCollection.countDocuments() == 0) { return createSerializeUsers(userCollection); }

        ArrayList<Document> documents = userCollection.find().into(new ArrayList<>());
        User[] users = new User[documents.size()];

        for (int i = 0; i < documents.size(); i++) {
            Document document = documents.get(i);
            users[i] = switch (document.getString("type")) {
                case "TravelingUser" -> new TravelingUser(document);
                case "BusinessUser"  -> new BusinessUser(document);
                case "StandardUser"  -> new StandardUser(document);
                default              -> throw new IllegalArgumentException("Unknown user type: " + document.getString("type"));
            };
        }
        return users;
    }

    static void main() {
        KafkaProducer<String, String> producer = createProducer();
        KafkaConsumer<String, String> consumer = createConsumer();

        MongoClient client = MongoClients.create(System.getenv().getOrDefault("MONGODB", "mongodb://mongodb:password@localhost:27017"));
        MongoDatabase database = client.getDatabase("payments_db");
        MongoCollection<Document> userCollection = database.getCollection("users");
        MongoCollection<Document> paymentCollection = database.getCollection("payments");
        MongoCollection<Document> dateCollection = database.getCollection("date");

        // TODO indexing

        LocalDate date;
        if (dateCollection.countDocuments() == 0) {
            date = LocalDate.now();
            dateCollection.insertOne(new Document("date", date.toString()));
        } else {
            date = LocalDate.parse(Objects.requireNonNull(dateCollection.find().first()).getString("date"));
        }

        User[] users = loadUsers(userCollection);
        Payment.Executor executor = new Payment.Executor(10000);

        String command = pollOne(consumer);
        while (!"close".equalsIgnoreCase(command)) {
            for (User user : users) { executor.addPayments(user.pay(date)); }
            ArrayList<Document> documents = executor.executeAll();

            paymentCollection.insertMany(documents);
            for (Document document : documents) {
                String json = document.toJson();
                producer.send(new ProducerRecord<>("psd_visualizer", json));
                producer.send(new ProducerRecord<>("psd_analyzer", json));
            }

            date = date.plusDays(1);
            dateCollection.updateOne(new Document(), new Document("$set", new Document("date", date.toString())));

            command = pollOne(consumer);
        }

        producer.flush();
        producer.close();
        consumer.close();
        client.close();
        PaymentCard.unregisterAll();
    }
}

// TODO for fraud injections better to have access to everything from User and pick user + card id
// test stuff
// data might not always have timestamps in order
// load commands from kafka and inject FraudPayments
