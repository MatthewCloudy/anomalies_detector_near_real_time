package main;

import java.time.LocalDate;

import static main.Locations.POLISH_CITIES;

public class StandardUser extends User {
    public StandardUser() {
        super();

        int dayStart = (int) Math.clamp(RANDOM.nextGaussian() * 2.0d + 7.5d, 4.0d, 11.0d);
        double spendingsMultiplier = Math.clamp(RANDOM.nextGaussian() * 0.2d + 1.0d, 0.5d, 1.5d);

        long cardLimit = Math.clamp((long) (RANDOM.nextGaussian() * 500.0d + 500.0d), 100, 10000);
        long cardLimitGr = cardLimit * (long) spendingsMultiplier / 100 * 10000;

        this.cards = new PaymentCard[]{new PaymentCard(id, cardLimitGr)};

        Location home = RANDOM.nextInt(2) == 1
            ? Location.randomPolishLocation()
            : POLISH_CITIES[RANDOM.nextInt(POLISH_CITIES.length)];

        this.scheduler = new EventScheduler(
            RANDOM.nextInt(3) != 1,                      // employed
            home,                                        // home
            new int[]{0, 0, 1, 1, 1, 1, 2,  2,  3,  4},  // yearly travels
            new int[]{7, 7, 7, 7, 7, 7, 14, 14, 14, 14}, // travel lengths
            0.5,                                         // chance for international travel
            new int[]{0},                                // yearly business trips
            new int[]{0},                                // business trip lengths
            0                                            // chance for international travel
        );

        this.generator = new PaymentGenerator(
            100.0d / 365.0d,                             // daily small payments
            50.0d / 365.0d,                              // daily medium payments
            2.0d / 365.0d,                               // daily big payments
            dayStart,
            spendingsMultiplier
        );
    }

    @Override
    protected PaymentCard getCard(LocalDate date, EventScheduler.Event event) { return cards[0]; }
}
