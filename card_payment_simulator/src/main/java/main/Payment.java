package main;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

public class Payment {
    protected static long lastId = 0;

    protected final PaymentCard card;
    protected final long amountGr;
    protected final LocalDateTime dateTime;
    protected final LocalDateTime utcTime;
    protected final Location location;

    public Payment(PaymentCard card, double amount, LocalDateTime dateTime, Location location) {
        this.card = card;
        this.amountGr = (long) (amount * 100);
        this.dateTime = dateTime;
        this.utcTime = location.normalizeTime(dateTime);
        this.location = location;
    }

    protected void execute() {
        long paymentId = ++lastId;

        card.trustedWithdraw(amountGr, utcTime);

        String json =
            "{\n" +
            "    \"paymentId\": " + paymentId + ",\n" +
            "    \"cardId\": " + card.getId() + ",\n" +
            "    \"ownerId\": " + card.getOwnerId() + ",\n" +
            "    \"remainingLimitGr\": " + card.getCurrentLimitGr() + ",\n" +
            "    \"amountGr\": " + amountGr + ",\n" +
            "    \"localMsEpoch\": " + dateTime.toInstant(ZoneOffset.UTC).toEpochMilli() + ",\n" +
            "    \"utcMsEpoch\": " + utcTime.toInstant(ZoneOffset.UTC).toEpochMilli() + ",\n" +
            "    \"latitude\": " + location.getLatitude() + ",\n" +
            "    \"longtitude\": " + location.getLongitude() + ",\n" +
            "}";

        System.out.println(json); // TODO
    }

    public static class Executor {
        // simulated payments are mass created per day and have to be sorted before sending
        ArrayList<Payment> payments;

        public Executor(int expectedSize) { payments = new ArrayList<>(expectedSize); }

        public void addPayments(Payment[] payments) { Collections.addAll(this.payments, payments); }

        public void executeAll() {
            payments.sort(Comparator.comparing(p -> p.utcTime));
            for (Payment payment : payments) { payment.execute(); }
            payments.clear();
        }
    }
}
