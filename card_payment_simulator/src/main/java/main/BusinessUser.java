package main;

import org.bson.Document;

import java.time.LocalDate;
import static main.Locations.POLISH_CITIES;

public class BusinessUser extends User {
    public BusinessUser() {
        super();

        double dailySmallPayments = 100.0d / 365.0d;
        double dailyMediumPayments = 50.0d / 365.0d;
        double dailyBigPayments = 2.0d / 365.0d;
        int dayStart = Math.clamp((long) Rng.gauss(7.5, 2), 4, 11);
        double spendingsMultiplier = Math.clamp(Rng.gauss(2, 1), 0.5d, 5.0d);

        this.generator = new PaymentGenerator(dailySmallPayments, dailyMediumPayments, dailyBigPayments, dayStart, spendingsMultiplier);

        long cardLimit = Math.clamp((long) Rng.gauss(500, 500), 100, 10000);
        long cardLimitGr = cardLimit * (long) spendingsMultiplier / 100 * 10000;

        this.cards = new PaymentCard[]{
            new PaymentCard(userId, cardLimitGr),
            new PaymentCard(userId, cardLimitGr)
        };

        boolean isEmployed = true;
        Location home = Rng.pick(POLISH_CITIES);
        double travelChance = Rng.settleChance(Rng.pick(new double[]{0, 0, 1, 1, 1, 1, 2,  2,  3,  4}) / 52.0d, 0.25);
        int travelLength = Rng.pick(new int[]{7, 7, 7, 7, 7, 7, 14, 14, 14, 14});
        double globalTravelChance = Rng.settleChance(0.5, 0.25);
        double businessTripChance = Rng.settleChance(Rng.pick(new double[]{0, 0, 0, 0, 0, 1, 1, 2, 3, 4}) / 52.0d, 0.25);
        int businessTripLength = Rng.pick(new int[]{2, 2, 5, 5, 5, 5, 12, 12, 19, 26});
        double globalBusinessTripChance = Rng.settleChance(0.5, 0.25);

        this.scheduler = new EventScheduler(isEmployed, home, travelChance, travelLength, globalTravelChance,
            globalBusinessTripChance, businessTripLength, businessTripChance);
    }

    public BusinessUser(Document serialized) { super(serialized); }

    public Document serialize() { return super.serialize().append("type", "BusinessUser"); }

    @Override
    protected PaymentCard getCard(LocalDate date, EventScheduler.Event event) {
        if (event.type() == EventType.BUSINESS_TRIP) { return cards[1]; }
        else                                         { return cards[0]; }
    }
}
