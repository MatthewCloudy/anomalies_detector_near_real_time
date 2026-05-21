package main;

import org.bson.Document;

import java.time.LocalDate;
import static main.Locations.POLISH_CITIES;

public class StandardUser extends User {
    public StandardUser() {
        super();

        double dailySmallPayments = 100.0d / 365.0d;
        double dailyMediumPayments = 50.0d / 365.0d;
        double dailyBigPayments = 2.0d / 365.0d;
        int dayStart = Math.clamp((long) Rng.gauss(7.5, 2), 4, 11);
        double spendingsMultiplier = Math.clamp(Rng.gauss(1, 0.2), 0.5, 5);

        this.generator = new PaymentGenerator(dailySmallPayments, dailyMediumPayments, dailyBigPayments, dayStart, spendingsMultiplier);

        long cardLimit = Math.clamp((long) Rng.gauss(500, 500), 100, 10000);
        long cardLimitGr = cardLimit * (long) spendingsMultiplier / 100 * 10000;

        this.cards = new PaymentCard[]{new PaymentCard(userId, cardLimitGr)};

        boolean isEmployed = Rng.chance(2, 3);
        Location home = Rng.chance(1, 2) ? Rng.polishLocation() : Rng.pick(POLISH_CITIES);
        double travelChance = Rng.settleChance(Rng.pick(new double[]{0, 0, 1, 1, 1, 1, 2,  2,  3,  4}) / 52.0d, 0.25);
        int travelLength = Rng.pick(new int[]{7, 7, 7, 7, 7, 7, 14, 14, 14, 14});
        double globalTravelChance = Rng.settleChance(0.5, 0.25);
        double businessTripChance = 0;
        int businessTripLength = 0;
        double globalBusinessTripChance = 0;

        this.scheduler = new EventScheduler(isEmployed, home, travelChance, travelLength, globalTravelChance,
            globalBusinessTripChance, businessTripLength, businessTripChance);
    }

    public StandardUser(Document serialized) { super(serialized); }

    public Document serialize() { return super.serialize().append("type", "StandardUser"); }

    @Override
    protected PaymentCard getCard(LocalDate date, EventScheduler.Event event) { return cards[0]; }
}
