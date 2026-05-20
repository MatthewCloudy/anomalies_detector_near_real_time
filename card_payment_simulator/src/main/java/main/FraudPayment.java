package main;

import java.time.LocalDateTime;

public class FraudPayment extends Payment {
    public FraudPayment(PaymentCard card, double amount, LocalDateTime dateTime, Location location) {
        super(card, amount, dateTime, location);
    }

    @Override
    public void execute() { if (card.canAfford(amountGr)) { super.execute(); } }
}
