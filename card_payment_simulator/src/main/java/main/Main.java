package main;

import java.time.LocalDate;

public class Main {
    static void main(String[] args) {
        User[] users = new User[8000];

        for (int i = 0; i < users.length; i++) {
            if (i < 500)       { users[i] = new TravelingUser(); }
            else if (i < 1000) { users[i] = new BusinessUser(); }
            else               { users[i] = new StandardUser(); }
        }

        Payment.Executor executor = new Payment.Executor(10000);

        LocalDate date = LocalDate.now();
        for (int i = 0; i < 1; i++) {
            for (User user : users) { executor.addPayments(user.pay(date)); }
            executor.executeAll();
            date.plusDays(1);
        }

        for (int i = 1; i < 10001; i++) {
            PaymentCard.getCard(i).unregister();
        }

        // mongo + kafka connections
        // test stuff
        // data might not always have timestamps in order
        // TODO adjust user proportions in docs
        // 500: 2000
        // 500: 1000
        // 7000: 7000
        // load commands from kafka and inject FraudPayments
    }
}
