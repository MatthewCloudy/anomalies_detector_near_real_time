package main.flink;

import main.model.Anomaly;
import main.model.AnomalyType;
import main.model.PaymentEvent;
import main.stats.CardStats;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LocationShiftRule implements AnomalyRule {
    /** Minimalny dystans — ignoruj lokalne / europejskie dojazdy. */
    private static final double MIN_DISTANCE_KM = 2000.0;
    /** Maks. czas między płatnościami — dłuższy = legalny lot. */
    private static final long MAX_DELTA_MS = 3 * 3_600_000L;
    /** Wymagana średnia prędkość (km/h) w tym oknie. */
    private static final double MIN_SPEED_KMH = 1500.0;

    @Override
    public List<Anomaly> detect(PaymentEvent event, CardStats stats) {
        List<Anomaly> anomalies = new ArrayList<>();

        if (stats.getLastUtcMsEpoch() == 0) {
            return anomalies;
        }

        double distanceKm = haversineKm(
            stats.getLastLatitude(),
            stats.getLastLongitude(),
            event.getLatitude(),
            event.getLongitude()
        );

        long deltaMillis = event.getUtcMsEpoch() - stats.getLastUtcMsEpoch();
        if (deltaMillis <= 0 || deltaMillis > MAX_DELTA_MS) {
            return anomalies;
        }

        if (distanceKm < MIN_DISTANCE_KM) {
            return anomalies;
        }

        double hours = deltaMillis / 3_600_000.0;
        double speedKmh = distanceKm / Math.max(hours, 0.001);

        if (speedKmh >= MIN_SPEED_KMH) {
            anomalies.add(new Anomaly(
                event.getCardId(),
                event.getUserId(),
                event.getUtcMsEpoch(),
                System.currentTimeMillis(),
                new ArrayList<>(Collections.singletonList(AnomalyType.LOCATION_SHIFT)),
                "Location shift",
                speedKmh,
                event.getAmountGr(),
                event.getRemainingLimitGr(),
                event.getLatitude(),
                event.getLongitude(),
                event.getLocalMsEpoch()
            ));
        }

        return anomalies;
    }

    private double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
            + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
            * Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }
}
