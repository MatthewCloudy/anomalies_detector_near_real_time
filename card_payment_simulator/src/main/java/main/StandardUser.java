package main;

import java.time.LocalDate;
import static main.Locations.POLISH_CITIES;

public class StandardUser extends User {
    public StandardUser() {
        super();

        int dayStart = Math.clamp((long) Rng.gauss(7.5, 2), 4, 11);
        double spendingsMultiplier = Math.clamp(Rng.gauss(1, 0.2), 0.5, 5);

        long cardLimit = Math.clamp((long) Rng.gauss(500, 500), 100, 10000);
        long cardLimitGr = cardLimit * (long) spendingsMultiplier / 100 * 10000;

        this.cards = new PaymentCard[]{new PaymentCard(id, cardLimitGr)};

        Location home = Rng.chance(1, 2) ? Rng.polishLocation() : Rng.pick(POLISH_CITIES);

        this.scheduler = new EventScheduler(
            Rng.chance(2, 3),                            // employed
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
