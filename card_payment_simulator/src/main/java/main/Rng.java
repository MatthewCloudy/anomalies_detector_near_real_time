package main;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Random;

public class Rng {
    protected static final Random RANDOM = new Random();

    public static int poisson(double lambda) {
        double l = Math.exp(-lambda);
        int k = 0;
        double p = 1.0;

        do { k++; p *= RANDOM.nextDouble(); } while (p > l);

        return k - 1;
    }

    public static double gauss(double mean, double stdev) { return mean + RANDOM.nextGaussian() * stdev; }

    public static double uniform(double min, double max) { return min + RANDOM.nextDouble() * (max - min); }
    public static long   uniform(long min,   long max)   { return min + RANDOM.nextLong(max - min + 1); }

    public static boolean chance(int numerator, int denominator) { return RANDOM.nextInt(denominator) < numerator; }
    public static boolean chance(double chance)                  { return RANDOM.nextDouble() < chance; }

    public static double settleChance(double base, double stdev) {
        if (base == 0.0) return 0.0;
        return Math.clamp(gauss(base, stdev), 0.0, 1.0);
    }

    public static <T> T  pick(T[] array)      { return array[RANDOM.nextInt(array.length)]; }
    public static int    pick(int[] array)    { return array[RANDOM.nextInt(array.length)]; }
    public static double pick(double[] array) { return array[RANDOM.nextInt(array.length)]; }

    public static LocalDateTime datetimeNear(LocalDate date, double hour, long deltaSeconds) {
        return date.atStartOfDay().plusSeconds((long) (hour * 3600) + uniform(-deltaSeconds, deltaSeconds));
    }

    public static Location polishLocation() {
        return new Location(new Location(54.1d, 14.5d, 2.0d), new Location(49.9d, 23.2d, 2.0d));
    }
}
