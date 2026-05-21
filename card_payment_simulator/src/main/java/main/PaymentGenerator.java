package main;

import org.bson.Document;

import java.time.*;
import static main.EventType.*;

public class PaymentGenerator {
    protected final double dailySmallPayments;
    protected final double dailyMediumPayments;
    protected final double dailyBigPayments;

    protected int dayStart;
    protected double spendingsMultiplier;

    public PaymentGenerator(double dailySmallPayments, double dailyMediumPayments, double dailyBigPayments,
                            int dayStart, double spendingsMultiplier) {
        this.dailySmallPayments = dailySmallPayments;
        this.dailyMediumPayments = dailyMediumPayments;
        this.dailyBigPayments = dailyBigPayments;
        this.dayStart = dayStart;
        this.spendingsMultiplier = spendingsMultiplier;
    }

    public PaymentGenerator(Document serialized) {
        this(
            serialized.getDouble("dailySmallPayments"),
            serialized.getDouble("dailyMediumPayments"),
            serialized.getDouble("dailyBigPayments"),
            serialized.getInteger("dayStart"),
            serialized.getDouble("spendingsMultiplier")
        );
    }

    protected LocalDateTime buildTimestamp(LocalDate date, boolean isTimeStructured) {
        double hours = dayStart;
        if (isTimeStructured) { hours += Math.clamp(Rng.gauss(9.75, 0.25), 9.25, 16.0); }
        else                  { hours += Rng.uniform(0.0, 16.0); }

        long nanosPerDay = 24L * 60L * 60L * 1000000000L;
        long nanos = (long) (hours / 24.0 * nanosPerDay);

        LocalDate actualDate = (hours < 24.0) ? date : date.plusDays(1);
        LocalTime time = LocalTime.ofNanoOfDay(nanos % nanosPerDay);
        return LocalDateTime.of(actualDate, time);
    }

    private boolean isTooClose(LocalDateTime time, LocalDateTime[] times) {
        for (LocalDateTime t : times) {
            if (t != null && Math.abs(Duration.between(time, t).toMinutes()) < 5) {
                return true;
            }
        }
        return false;
    }

    public Payment[] generatePayments(LocalDate date, EventScheduler.Event event, PaymentCard card) {
        double travelSpendingsMultiplier = event.type() == TRAVEL ? 2.0d : 1.0d;
        double travelFrequencyMultiplier = event.type() == TRAVEL ? 5.0d : 1.0d;

        double multiplier = spendingsMultiplier * travelSpendingsMultiplier;

        int smallPayments = Rng.poisson(dailySmallPayments * travelFrequencyMultiplier);
        int mediumPayments = Rng.poisson(dailyMediumPayments * travelFrequencyMultiplier);
        int bigPayments = Rng.poisson(dailyBigPayments * travelFrequencyMultiplier);

        int bigMediumPayments = bigPayments + mediumPayments;
        int allPayments = bigMediumPayments + smallPayments;

        double amount;
        LocalDateTime datetime;
        LocalDateTime[] times = new LocalDateTime[allPayments];
        Payment[] payments = new Payment[allPayments];

        for (int i = 0; i < allPayments; i++) {
            if (i < bigPayments)            { amount = Rng.uniform(1000, 10000); }
            else if (i < bigMediumPayments) { amount = Rng.gauss(200, 50); }
            else                            { amount = Rng.gauss(50, 30); }
            amount = Math.max(1.0, amount * multiplier);

            boolean isTimeStructured = i < bigMediumPayments && (event.type() == WORK || event.type() == BUSINESS_TRIP);
            do {
                datetime = buildTimestamp(date, isTimeStructured);
            } while (isTooClose(datetime, times)); // 5 minute gap between payments

            times[i] = datetime;
            payments[i] = new Payment(card, amount, datetime, new Location(event.location()));
        }

        return payments;
    }

    public Document serialize() {
        return new Document()
            .append("dailySmallPayments", dailySmallPayments)
            .append("dailyMediumPayments", dailyMediumPayments)
            .append("dailyBigPayments", dailyBigPayments)
            .append("dayStart", dayStart)
            .append("spendingsMultiplier", spendingsMultiplier);
    }
}
