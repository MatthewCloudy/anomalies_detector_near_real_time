package main;

import org.bson.Document;

import java.time.LocalDate;

public class TravelingUser extends User {
    public TravelingUser() {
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
            new PaymentCard(userId, cardLimitGr),
            new PaymentCard(userId, cardLimitGr),
            new PaymentCard(userId, cardLimitGr),
        };

        boolean isEmployed = Rng.chance(1, 2);
        Location home = Rng.polishLocation();
        double travelChance = Rng.settleChance(Rng.pick(new double[]{4, 4, 5, 6, 7, 8, 8, 10, 12, 12}) / 52.0d, 0.25);
        int travelLength = Rng.pick(new int[]{7, 7, 7, 14, 14, 14, 14, 28, 28, 28});
        double globalTravelChance = Rng.settleChance(0.8, 0.25);
        double businessTripChance = 0;
        int businessTripLength = 0;
        double globalBusinessTripChance = 0;

        this.scheduler = new EventScheduler(isEmployed, home, travelChance, travelLength, globalTravelChance,
            globalBusinessTripChance, businessTripLength, businessTripChance);
    }

    public TravelingUser(Document serialized) { super(serialized); }

    public Document serialize() { return super.serialize().append("type", "TravelingUser"); }

    @Override
    protected PaymentCard getCard(LocalDate date, EventScheduler.Event event) { return Rng.pick(cards); }
}
