package main;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import org.bson.Document;

public class Payment {
    protected final PaymentCard card;
    protected final long amountGr;
    protected final LocalDateTime localTime;
    protected final LocalDateTime utcTime;
    protected final Location location;

    public Payment(PaymentCard card, double amountZl, LocalDateTime localTime, Location location) {
        this.card = card;
        this.amountGr = (long) (amountZl * 100);
        this.localTime = localTime;
        this.utcTime = location.normalizeTime(localTime);
        this.location = location;
    }

    protected Document execute() {
        card.trustedWithdraw(amountGr, utcTime);
        return new Document()
            .append("cardId", card.getCardId())
            .append("userId", card.getUserId())
            .append("remainingLimitGr", card.getCurrentLimitGr())
            .append("amountGr", amountGr)
            .append("localMsEpoch", localTime.toInstant(ZoneOffset.UTC).toEpochMilli())
            .append("utcMsEpoch", utcTime.toInstant(ZoneOffset.UTC).toEpochMilli())
            .append("latitude", location.getLatitude())
            .append("longitude", location.getLongitude())
            .append("isFraud", false)
            .append("groundTruth", false);
    }

    public static class Executor {
        protected final ArrayList<Payment> payments;

        public Executor(int expectedSize) { payments = new ArrayList<>(expectedSize); }

        public void addPayments(Payment[] payments) { Collections.addAll(this.payments, payments); }

        public ArrayList<Document> executeAll() {
            ArrayList<Document> documents = new ArrayList<>(payments.size());
            payments.sort(Comparator.comparing(p -> p.utcTime));

            for (Payment payment : payments) {
                Document d = payment.execute();
                if (d != null) { documents.add(d); }
            }

            payments.clear();
            return documents;
        }
    }
}
