package main;

import org.bson.Document;
import java.time.*;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public abstract class User {
    protected static long lastId = 0;

    protected long userId;
    protected PaymentCard[] cards;
    protected DayScheduler scheduler;
    protected PaymentGenerator generator;

    protected DayScheduler.Day day;
    protected Payment[] payments;

    protected User() { this.userId = ++lastId; }

    protected User(Document serialized) {
        this.userId = serialized.getLong("userId");
        lastId = Math.max(lastId, this.userId);

        List<Document> cardDocs = serialized.getList("cards", Document.class);
        this.cards = cardDocs.stream().map(PaymentCard::new).toArray(PaymentCard[]::new);

        this.scheduler = new DayScheduler(serialized.get("scheduler", Document.class));
        this.generator = new PaymentGenerator(serialized.get("generator", Document.class));
    }

    public long getUserId() { return userId; }

    public PaymentCard[] getCards() { return cards; }

    public DayScheduler.Day getDay() { return day; }

    public Payment[] getPayments() { return payments; }

    protected Document serialize() {
        List<Document> cardDocs = Arrays.stream(cards).map(PaymentCard::serialize).collect(Collectors.toList());

        return new Document()
            .append("userId",userId)
            .append("cards", cardDocs)
            .append("scheduler", scheduler.serialize())
            .append("generator", generator.serialize());
    }

    public void newDay(LocalDate date) {
        for (PaymentCard card : cards) { card.resetLimit(); }
        day = scheduler.scheduleDay(date);
        payments = generator.generatePayments(day, pickCard(day));
    }

    abstract protected PaymentCard pickCard(DayScheduler.Day day);
}
