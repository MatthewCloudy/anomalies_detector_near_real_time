package main.flink.window;

import main.model.PaymentEvent;

import java.util.ArrayList;
import java.util.List;

public final class BurstClusterLogic {
    private BurstClusterLogic() {}

    public static List<PaymentEvent> findCluster(
        List<PaymentEvent> events,
        int threshold,
        double samePlaceKm,
        double minLimitRatio,
        double maxAmountSpread
    ) {
        List<PaymentEvent> large = new ArrayList<>();
        for (PaymentEvent event : events) {
            if (isLargeRelativeToLimit(event, minLimitRatio)) {
                large.add(event);
            }
        }

        if (large.size() < threshold) {
            return List.of();
        }

        double centroidLat = 0.0;
        double centroidLon = 0.0;
        for (PaymentEvent event : large) {
            centroidLat += event.getLatitude();
            centroidLon += event.getLongitude();
        }
        centroidLat /= large.size();
        centroidLon /= large.size();

        List<PaymentEvent> nearby = new ArrayList<>();
        for (PaymentEvent event : large) {
            if (distanceKm(
                event.getLatitude(),
                event.getLongitude(),
                centroidLat,
                centroidLon
            ) <= samePlaceKm) {
                nearby.add(event);
            }
        }

        if (nearby.size() < threshold || !amountsSimilar(nearby, maxAmountSpread)) {
            return List.of();
        }

        return nearby;
    }

    private static boolean isLargeRelativeToLimit(PaymentEvent event, double minLimitRatio) {
        long limitBefore = event.getAmountGr() + event.getRemainingLimitGr();
        return limitBefore > 0 && event.getAmountGr() >= minLimitRatio * limitBefore;
    }

    private static boolean amountsSimilar(List<PaymentEvent> events, double maxAmountSpread) {
        long minAmount = Long.MAX_VALUE;
        long maxAmount = Long.MIN_VALUE;
        for (PaymentEvent event : events) {
            minAmount = Math.min(minAmount, event.getAmountGr());
            maxAmount = Math.max(maxAmount, event.getAmountGr());
        }
        if (minAmount <= 0) {
            return false;
        }
        return maxAmount <= minAmount * (1.0 + maxAmountSpread);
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
