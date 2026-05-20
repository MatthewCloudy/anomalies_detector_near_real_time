package main;

import java.time.*;
import java.util.Random;


public abstract class User {
    protected static final Random RANDOM = new Random();
    protected static int lastId = 0;

    protected int id;
    protected Location home;
    protected Location nearestCity;
    protected Location location;
    protected EventScheduler scheduler;
    protected PaymentGenerator generator;

    public User() {
        this.id = lastId;
        lastId++;
    }

    public void pay(LocalDate date) {
        EventScheduler.Event event = scheduler.getEvent(date);

        generator.generatePayment(date, event);
    }
}

// timezones
// TODO card limit! if its crossed raise it for the day (in the json)
// cards: static card registry and separate class for cards, getCardByID() for theft
// pre-sorting payment object and proper with global id
// mongo + kafka connections
