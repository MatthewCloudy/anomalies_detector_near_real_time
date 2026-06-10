package main;

import java.time.LocalDateTime;

public class FraudGenerator {
    private final User[] users;

    protected User findUser(long userId) {
        for (User user : users) {
            if (user.getUserId() == userId) { return user; }
        }
        return null;
    }

    protected PaymentCard findCard(User user, long cardId) {
        for (PaymentCard card : user.getCards()) {
            if (card.getCardId() == cardId) { return card; }
        }
        return null;
    }

    public FraudGenerator(User[] users) { this.users = users; }

    Payment[] localMassWithdraws(long userId, long cardId) {
        User user = findUser(userId);
        if (user == null) { return new Payment[0]; }
        PaymentCard card = findCard(user, cardId);
        if (card == null) { return new Payment[0]; }

        double limitZl = (double) card.getMaxLimitGr() / 100;

        FraudPayment[] payments = new FraudPayment[20];
        for (int i = 0; i < 20; i++) {
            Location location = new Location(user.getDay().location());

            LocalDateTime datetime = user.getDay().date().atStartOfDay().plusSeconds(Rng.uniform(3600*8, 3600*23));

            payments[i] = new FraudPayment(card, limitZl / 10, datetime, location);
        }
        return payments;
    }

    Payment[] localBigWithdraw(long userId, long cardId) {
        User user = findUser(userId);
        if (user == null) { return new Payment[0]; }
        PaymentCard card = findCard(user, cardId);
        if (card == null) { return new Payment[0]; }

        Location location = new Location(user.getDay().location());

        LocalDateTime baseTime = Rng.datetimeNear(user.getDay().date(), Rng.uniform(8, 23), 120);

        double valueZl = (double) card.getMaxLimitGr() / 100.0;

        FraudPayment[] payments = new FraudPayment[5];
        for (int i = 0; i < 5; i++) {
            double value = valueZl * (0.9 - i * 0.1); // 90%, 80%, ..., 50% - the first passing payment will be the only one occurring

            LocalDateTime paymentTime = baseTime.plusSeconds(10 * i);

            payments[i] = new FraudPayment(card, value, paymentTime, location);
        }
        return payments;
    }

    Payment[] localWithdrawSpam(long userId, long cardId) {
        User user = findUser(userId);
        if (user == null) { return new Payment[0]; }
        PaymentCard card = findCard(user, cardId);
        if (card == null) { return new Payment[0]; }

        double limitZl = (double) card.getMaxLimitGr() / 100;
        double hour = Rng.uniform(8, 23);

        FraudPayment[] payments = new FraudPayment[20];
        for (int i = 0; i < 20; i++) {
            Location location = new Location(user.getDay().location());

            LocalDateTime datetime = Rng.datetimeNear(user.getDay().date(), hour, 600);

            payments[i] = new FraudPayment(card, limitZl / 20, datetime, location);
        }
        return payments;
    }

    Payment[] globalWithdrawSpam(long userId, long cardId) {
        User user = findUser(userId);
        if (user == null) { return new Payment[0]; }
        PaymentCard card = findCard(user, cardId);
        if (card == null) { return new Payment[0]; }

        double limitZl = (double) card.getMaxLimitGr() / 100;
        double hour = Rng.uniform(8, 23);

        FraudPayment[] payments = new FraudPayment[20];
        for (int i = 0; i < 20; i++) {
            Location location = new Location();

            LocalDateTime datetime = Rng.datetimeNear(user.getDay().date(), hour, 600);

            payments[i] = new FraudPayment(card, limitZl / 20, datetime, location);
        }
        return payments;
    }
}
