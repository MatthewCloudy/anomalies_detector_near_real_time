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

            LocalDateTime datetime = Rng.datetimeNear(user.getDay().date(), Rng.uniform(1, 23), 120);
            datetime = location.localizeTime(datetime);

            payments[i] = new FraudPayment(card, limitZl / 10, datetime, location);
        }
        return payments;
    }

    Payment[] globalMassWithdraws(long userId, long cardId) {
        User user = findUser(userId);
        if (user == null) { return new Payment[0]; }
        PaymentCard card = findCard(user, cardId);
        if (card == null) { return new Payment[0]; }

        double limitZl = (double) card.getMaxLimitGr() / 100;

        FraudPayment[] payments = new FraudPayment[20];
        for (int i = 0; i < 20; i++) {
            Location location = new Location();

            LocalDateTime datetime = Rng.datetimeNear(user.getDay().date(), Rng.uniform(1, 23), 120);
            datetime = location.localizeTime(datetime);

            payments[i] = new FraudPayment(card, limitZl / 10, datetime, location);
        }
        return payments;
    }
}
