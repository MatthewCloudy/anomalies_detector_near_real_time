package main;

import java.time.LocalDate;
import java.util.*;
import org.bson.Document;

public class Main {
    static void main() {
        KafkaHandler kafka = new KafkaHandler();
        MongoHandler mongo = new MongoHandler();

        User[] users = mongo.loadUsers();
        LocalDate date = mongo.loadDate();
        Payment.Executor executor = new Payment.Executor(10000);
        FraudGenerator fraudGenerator = new FraudGenerator(users);

        Command command = kafka.pollCommand();
        while (!command.isShutdown()) {
            for (User user : users) {
                user.newDay(date);
                executor.addPayments(user.getPayments());
            }
            command.appendFraudPayments(executor, fraudGenerator);

            ArrayList<Document> documents = executor.executeAll();
            List<Document> cleaned = documents.stream()
                .map(doc -> {
                    Document copy = new Document(doc);
                    copy.remove("isFraud");
                    copy.remove("groundTruth");
                    return copy;
                })
                .toList();

            kafka.sendPayments(documents, cleaned);
            mongo.sendPayments(cleaned);

            date = date.plusDays(1);
            mongo.updateDate(date);

            command = kafka.pollCommand();
        }

        kafka.close();
        mongo.close();
    }
}
