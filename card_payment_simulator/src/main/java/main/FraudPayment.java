package main;

import org.bson.Document;

import java.time.LocalDateTime;

public class FraudPayment extends Payment {
    public FraudPayment(PaymentCard card, double amountZl, LocalDateTime localTime, Location location) {
        super(card, amountZl, localTime, location);
    }

    @Override
    public Document execute() {
        if (!card.canAfford(amountGr)) { return null; }
        Document document = super.execute();
        document.put("isFraud", true);
        document.put("groundTruth", true);
        return document;
    }
}
