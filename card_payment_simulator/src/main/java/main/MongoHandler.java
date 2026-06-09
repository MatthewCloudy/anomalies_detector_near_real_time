package main;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import org.bson.Document;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class MongoHandler { // hardcoded, treat as an extension of Main
    private final MongoClient client;
    private final MongoCollection<Document> userCollection;
    private final MongoCollection<Document> paymentCollection;
    private final MongoCollection<Document> dateCollection;

    private void initializeMongo() {
        userCollection.createIndex(Indexes.ascending("userId"), new IndexOptions().unique(true));
        userCollection.createIndex(Indexes.ascending("cards.cardId"), new IndexOptions().unique(true));

        paymentCollection.createIndex(Indexes.compoundIndex(Indexes.ascending("cardId"), Indexes.descending("utcTime")));
        paymentCollection.createIndex(Indexes.compoundIndex(Indexes.ascending("userId"), Indexes.descending("utcTime")));

        dateCollection.insertOne(new Document("date", LocalDate.now().toString()));

        User[] users = new User[8000];
        for (int i = 0; i < users.length; i++) {
            if (i < 500)       { users[i] = new TravelingUser(); }
            else if (i < 1000) { users[i] = new BusinessUser(); }
            else               { users[i] = new StandardUser(); }
        }
        userCollection.insertMany(Arrays.stream(users).map(User::serialize).collect(Collectors.toList()));
    }

    public MongoHandler() {
        this.client = MongoClients.create(System.getenv().getOrDefault("MONGODB", "mongodb://mongodb:password@localhost:27017"));

        MongoDatabase database = client.getDatabase("psd");
        this.userCollection = database.getCollection("users");
        this.paymentCollection = database.getCollection("payments");
        this.dateCollection = database.getCollection("date");

        if (userCollection.countDocuments() == 0) { initializeMongo(); }
    }

    public User[] loadUsers() {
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

    public LocalDate loadDate() {
        return LocalDate.parse(Objects.requireNonNull(dateCollection.find().first()).getString("date"));
    }

    public void sendPayments(List<Document> payments) {
        if (payments.isEmpty()) { return; }
        paymentCollection.insertMany(payments);
    }

    public void updateDate(LocalDate date) {
        dateCollection.updateOne(new Document(), new Document("$set", new Document("date", date.toString())));
    }

    public void close() { client.close(); }
}
