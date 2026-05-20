package main;

import java.time.*;
import java.util.Random;

import static main.EventType.*;

public class PaymentGenerator {
    protected static final Random RANDOM = new Random();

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

    public static int nextPoisson(double lambda) {
        double l = Math.exp(-lambda);
        int k = 0;
        double p = 1.0;

        do { k++; p *= RANDOM.nextDouble(); } while (p > l);

        return k - 1;
    }

    protected LocalDateTime buildTimestamp(LocalDate date, boolean isTimeStructured) {
        int quarters;
        if (isTimeStructured) { quarters = 8 * 4 + nextPoisson(2.0d) + 1; }
        else                  { quarters = RANDOM.nextInt(16 * 4); }

        int minutes = dayStart * 60 + Math.min(quarters, 16 * 4 - 1) * 15;

        long nanos = (long) RANDOM.nextDouble(minutes, minutes + 15) * 60000000000L;
        long nanosOfDay = nanos % (24L * 60L * 60L * 1000000000L);

        LocalDate actualDate = (nanos == nanosOfDay) ? date : date.plusDays(1);
        LocalTime time = LocalTime.ofNanoOfDay(nanosOfDay);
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

        int smallPayments = nextPoisson(dailySmallPayments * travelFrequencyMultiplier);
        int mediumPayments = nextPoisson(dailyMediumPayments * travelFrequencyMultiplier);
        int bigPayments = nextPoisson(dailyBigPayments * travelFrequencyMultiplier);

        int bigMediumPayments = bigPayments + mediumPayments;
        int allPayments = bigMediumPayments + smallPayments;

        double amount;
        LocalDateTime datetime;
        LocalDateTime[] times = new LocalDateTime[allPayments];
        Payment[] payments = new Payment[allPayments];

        for (int i = 0; i < allPayments; i++) {
            if (i < bigPayments)            { amount = 1000.0 + RANDOM.nextDouble()   * 9000.0; }
            else if (i < bigMediumPayments) { amount = 200.0  + RANDOM.nextGaussian() * 50.0; }
            else                            { amount = 50.0   + RANDOM.nextGaussian() * 30.0; }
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
}
