package main;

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

    public FraudGenerator(User[] users) {
        this.users = users;
    }

    Payment[] localMassWithdraws(long userId, long cardId) {
        User user = findUser(userId);
        if (user == null) { return new Payment[0]; }

        PaymentCard card = findCard(user, cardId);
        if (card == null) { return new Payment[0]; }

        DayScheduler.Day day = user.getDay();

        // TODO generate fraud payments
        return new Payment[0];
    }
}
