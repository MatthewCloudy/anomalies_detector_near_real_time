package main;

public class TravelingUser extends User {
    public TravelingUser() {
        super();

        this.home = Location.randomPolishLocation();
        this.nearestCity = Locations.nearestPolishCity(this.home);
        this.location = this.home;

        this.scheduler = new EventScheduler(
            this.home,
            new int[]{4, 4, 5, 6, 7, 8, 8, 10, 12, 12},     // yearly travels
            new int[]{7, 7, 7, 14, 14, 14, 14, 28, 28, 28}, // travel lengths
            0.8,                                            // chance for international travel
            new int[]{0},                                   // yearly business trips
            new int[]{0},                                   // business trip lengths
            0                                               // chance for international travel
        );

        int dayStart = (int) Math.clamp(RANDOM.nextGaussian() * 2.0d + 7.5d, 4.0d, 11.0d);
        double spendingsMultiplier = Math.clamp(RANDOM.nextGaussian() + 2.0d, 0.5d, 5.0d);
        boolean isUnemployed = RANDOM.nextInt(2) == 1;

        this.generator = new PaymentGenerator(
            100.0d / 365.0d,                                // daily small payments
            50.0d / 365.0d,                                 // daily medium payments
            2.0d / 365.0d,                                  // daily big payments
            dayStart,
            spendingsMultiplier,
            isUnemployed
        );
    }
}
