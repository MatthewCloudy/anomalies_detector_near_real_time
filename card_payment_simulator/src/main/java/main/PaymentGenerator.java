package main;

import java.time.*;
import java.util.Arrays;
import java.util.Random;

import static main.EventType.*;

public class PaymentGenerator {
    private static final Random RANDOM = new Random();

    private final double dailySmallPayments;
    private final double dailyMediumPayments;
    private final double dailyBigPayments;

    protected int dayStart;
    protected double spendingsMultiplier;
    protected boolean isUnemployed;

    public PaymentGenerator(double dailySmallPayments, double dailyMediumPayments, double dailyBigPayments,
                            int dayStart, double spendingsMultiplier, boolean isUnemployed) {
        this.dailySmallPayments = dailySmallPayments;
        this.dailyMediumPayments = dailyMediumPayments;
        this.dailyBigPayments = dailyBigPayments;
        this.dayStart = dayStart;
        this.spendingsMultiplier = spendingsMultiplier;
        this.isUnemployed = isUnemployed;
    }

    public static int nextPoisson(double lambda) {
        double l = Math.exp(-lambda);
        int k = 0;
        double p = 1.0;

        do { k++; p *= RANDOM.nextDouble(); } while (p > l);

        return k - 1;
    }

    private LocalDateTime buildTimestamp(LocalDate date, boolean isTimeStructured) {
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

    public void generatePayment(LocalDate date, EventScheduler.Event event) {
        boolean isTimeStructured =
            !this.isUnemployed
            && (event.type() == NONE || event.type() == BUSINESS_TRIP)
            && !(date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY);

        double travelSpendingsMultiplier = event.type() == TRAVEL ? 2.0d : 1.0d;
        double travelFrequencyMultiplier = event.type() == TRAVEL ? 5.0d : 1.0d;

        double multiplier = spendingsMultiplier * travelSpendingsMultiplier;

        int smallPayments = nextPoisson(this.dailySmallPayments * travelFrequencyMultiplier);
        int mediumPayments = nextPoisson(this.dailyMediumPayments * travelFrequencyMultiplier);
        int bigPayments = nextPoisson(this.dailyBigPayments * travelFrequencyMultiplier);

        int bigMediumPayments = bigPayments + mediumPayments;
        int allPayments = bigMediumPayments + smallPayments;

        double[] amounts = new double[allPayments];
        LocalDateTime[] datetimes = new LocalDateTime[allPayments];

        double amount;
        LocalDateTime datetime;
        for (int i = 0; i < allPayments; i++) {
            if (i < bigPayments)            { amount = 1000.0 + RANDOM.nextDouble()   * 9000.0; }
            else if (i < bigMediumPayments) { amount = 200.0  + RANDOM.nextGaussian() * 50.0; }
            else                            { amount = 50.0   + RANDOM.nextGaussian() * 30.0; }

            do {
                datetime = buildTimestamp(date, i < bigMediumPayments && isTimeStructured);
            } while (isTooClose(datetime, datetimes)); // 5 minute gap between payments

            amounts[i] = Math.max(1.0, amount * multiplier);
            datetimes[i] = datetime;
        }

        System.out.println(Arrays.toString(amounts));
        System.out.println(Arrays.toString(datetimes));
    }
}
