package main.flink.hoeffding;

import main.model.PaymentEvent;

public final class FeatureExtractor {
    public static final int FEATURE_COUNT = 7;

    private FeatureExtractor() {}

    public static double[] extract(PaymentEvent event, LastPaymentContext last) {
        double[] features = new double[FEATURE_COUNT];
        features[0] = event.getAmountGr();
        features[1] = limitRatio(event.getAmountGr(), event.getRemainingLimitGr());
        features[2] = hourOfDay(event.getUtcMsEpoch());
        features[3] = event.getLatitude();
        features[4] = event.getLongitude();

        if (last == null) {
            features[5] = 0.0;
            features[6] = 0.0;
        } else {
            features[5] = minutesBetween(last.utcMsEpoch, event.getUtcMsEpoch());
            features[6] = distanceKm(last.latitude, last.longitude, event.getLatitude(), event.getLongitude());
        }

        return features;
    }

    private static double limitRatio(long amountGr, long remainingLimitGr) {
        long limitBefore = amountGr + remainingLimitGr;
        if (limitBefore <= 0) {
            return 0.0;
        }
        return amountGr / (double) limitBefore;
    }

    private static double hourOfDay(long utcMsEpoch) {
        return (utcMsEpoch / 3_600_000L) % 24L;
    }

    private static double minutesBetween(long previousUtcMs, long currentUtcMs) {
        if (currentUtcMs <= previousUtcMs) {
            return 0.0;
        }
        return (currentUtcMs - previousUtcMs) / 60_000.0;
    }

    private static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double earthRadiusKm = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
            + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
            * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadiusKm * c;
    }
}
