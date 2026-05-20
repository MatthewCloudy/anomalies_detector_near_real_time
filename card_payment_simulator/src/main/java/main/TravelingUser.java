package main;

import java.time.LocalDate;

public class TravelingUser extends User {
    public TravelingUser() {
        super();

        int dayStart = (int) Math.clamp(RANDOM.nextGaussian() * 2.0d + 7.5d, 4.0d, 11.0d);
        double spendingsMultiplier = Math.clamp(RANDOM.nextGaussian() + 2.0d, 0.5d, 5.0d);

        long cardLimit = Math.clamp((long) (RANDOM.nextGaussian() * 500.0d + 500.0d), 100, 10000);
        long cardLimitGr = cardLimit * (long) spendingsMultiplier / 100 * 10000;

        this.cards = new PaymentCard[]{
            new PaymentCard(id, cardLimitGr),
            new PaymentCard(id, cardLimitGr),
            new PaymentCard(id, cardLimitGr),
            new PaymentCard(id, cardLimitGr),
        };

        this.scheduler = new EventScheduler(
            RANDOM.nextInt(2) == 1,                         // employed
            Location.randomPolishLocation(),                // home
            new int[]{4, 4, 5, 6, 7, 8, 8, 10, 12, 12},     // yearly travels
            new int[]{7, 7, 7, 14, 14, 14, 14, 28, 28, 28}, // travel lengths
            0.8,                                            // chance for international travel
            new int[]{0},                                   // yearly business trips
            new int[]{0},                                   // business trip lengths
            0                                               // chance for international travel
        );

        this.generator = new PaymentGenerator(
            100.0d / 365.0d,                                // daily small payments
            50.0d / 365.0d,                                 // daily medium payments
            2.0d / 365.0d,                                  // daily big payments
            dayStart,
            spendingsMultiplier
        );
    }

    @Override
    protected PaymentCard getCard(LocalDate date, EventScheduler.Event event) {
        return cards[RANDOM.nextInt(cards.length)];
    }
}
