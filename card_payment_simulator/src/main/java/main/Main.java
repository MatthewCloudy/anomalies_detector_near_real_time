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

        String command = kafka.pollCommand();
        while (!"close".equalsIgnoreCase(command)) {
            for (User user : users) { executor.addPayments(user.pay(date)); }
            ArrayList<Document> documents = executor.executeAll();

            mongo.sendPayments(documents);
            kafka.sendPayments(documents);

            date = date.plusDays(1);
            mongo.updateDate(date);

            command = kafka.pollCommand();
        }

        kafka.close();
        mongo.close();
        PaymentCard.unregisterAll();
    }
}

// TODO for fraud injections better to have access to everything from User and pick user + card id
// test stuff
// data might not always have timestamps in order
// load commands from kafka and inject FraudPayments
