package main;

import org.bson.Document;

import java.time.LocalDateTime;

public class FraudPayment extends Payment {
    public FraudPayment(PaymentCard card, double amount, LocalDateTime dateTime, Location location) {
        super(card, amount, dateTime, location);
    }

    @Override
    public Document execute() {
        if (!card.canAfford(amountGr)) { return null; }
        return super.execute();
    }
}
