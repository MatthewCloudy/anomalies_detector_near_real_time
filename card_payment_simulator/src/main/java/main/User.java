package main;

import java.time.*;

public abstract class User {
    protected static long lastId = 0;

    protected long id;
    protected PaymentCard[] cards;
    protected EventScheduler scheduler;
    protected PaymentGenerator generator;

    public User() { this.id = ++lastId; }

    abstract protected PaymentCard getCard(LocalDate date, EventScheduler.Event event);

    public Payment[] pay(LocalDate date) {
        EventScheduler.Event event = scheduler.getEvent(date);
        PaymentCard card = getCard(date, event);
        return generator.generatePayments(date, event, card);
    }
}
