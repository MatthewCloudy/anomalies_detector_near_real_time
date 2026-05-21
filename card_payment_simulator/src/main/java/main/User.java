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
    protected EventScheduler scheduler;
    protected PaymentGenerator generator;

    protected User() { this.userId = ++lastId; }

    protected User(Document serialized) {
        this.userId = serialized.getLong("userId");
        lastId = Math.max(lastId, this.userId);

        List<Document> cardDocs = serialized.getList("cards", Document.class);
        this.cards = cardDocs.stream().map(PaymentCard::new).toArray(PaymentCard[]::new);

        this.scheduler = new EventScheduler(serialized.get("scheduler", Document.class));
        this.generator = new PaymentGenerator(serialized.get("generator", Document.class));
    }

    abstract protected PaymentCard getCard(LocalDate date, EventScheduler.Event event);

    protected Document serialize() {
        List<Document> cardDocs = Arrays.stream(cards).map(PaymentCard::serialize).collect(Collectors.toList());

        return new Document()
            .append("userId",userId)
            .append("cards", cardDocs)
            .append("scheduler", scheduler.serialize())
            .append("generator", generator.serialize());
    }

    public Payment[] pay(LocalDate date) {
        EventScheduler.Event event = scheduler.getEvent(date);
        PaymentCard card = getCard(date, event);
        return generator.generatePayments(date, event, card);
    }
}
