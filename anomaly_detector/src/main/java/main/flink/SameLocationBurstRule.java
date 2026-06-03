package main.flink;

import main.model.Anomaly;
import main.model.AnomalyType;
import main.model.PaymentEvent;
import main.stats.CardStats;
import org.apache.flink.api.common.state.ListState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Wykrywa serię podobnych, dużych wypłat w jednym miejscu (localMassWithdraws).
 * Po spełnieniu progu oznacza wszystkie pasujące płatności w oknie — nie tylko bieżącą.
 */
public class SameLocationBurstRule implements AnomalyRule {
    private static final long WINDOW_MS = 24 * 3_600_000L;
    private static final int THRESHOLD = 8;
    private static final double SAME_PLACE_KM = 10.0;
    /** Fraud w symulatorze to limit/10 (~10% limitu przed transakcją). */
    private static final double MIN_LIMIT_RATIO = 0.07;
    /** Odróżnia powtarzalne kwoty fraudu od mixu legalnych zakupów. */
    private static final double MAX_AMOUNT_SPREAD = 0.20;

    private final ListState<PaymentPoint> historyState;
    private final ListState<Long> alertedTimestampsState;

    public SameLocationBurstRule(
        ListState<PaymentPoint> historyState,
        ListState<Long> alertedTimestampsState
    ) {
        this.historyState = historyState;
        this.alertedTimestampsState = alertedTimestampsState;
    }

    @Override
    public List<Anomaly> detect(PaymentEvent event, CardStats stats) {
        long now = event.getUtcMsEpoch();
        long windowStart = now - WINDOW_MS;

        List<PaymentPoint> history = pruneHistory(readHistory(), windowStart);
        history.add(toPoint(event));
        writeHistory(history);

        Set<Long> alreadyAlerted = pruneAlerted(readAlerted(), windowStart);
        List<PaymentPoint> burst = findBurstMembers(history, windowStart);
        if (burst.size() < THRESHOLD) {
            return List.of();
        }

        List<Anomaly> anomalies = new ArrayList<>();
        long detectedAt = System.currentTimeMillis();
        for (PaymentPoint point : burst) {
            if (alreadyAlerted.contains(point.utcMs)) {
                continue;
            }
            anomalies.add(new Anomaly(
                event.getCardId(),
                event.getUserId(),
                point.utcMs,
                detectedAt,
                new ArrayList<>(Collections.singletonList(AnomalyType.SAME_LOCATION_BURST)),
                "Same location burst",
                burst.size(),
                point.amountGr,
                point.remainingLimitGr,
                point.latitude,
                point.longitude,
                point.localMsEpoch
            ));
            alreadyAlerted.add(point.utcMs);
        }

        writeAlerted(alreadyAlerted);
        return anomalies;
    }

    private List<PaymentPoint> findBurstMembers(List<PaymentPoint> history, long windowStart) {
        List<PaymentPoint> largeSimilar = new ArrayList<>();
        for (PaymentPoint point : history) {
            if (point.utcMs < windowStart || !isLargeRelativeToLimit(point)) {
                continue;
            }
            largeSimilar.add(point);
        }

        if (largeSimilar.size() < THRESHOLD) {
            return List.of();
        }

        double centroidLat = 0.0;
        double centroidLon = 0.0;
        for (PaymentPoint point : largeSimilar) {
            centroidLat += point.latitude;
            centroidLon += point.longitude;
        }
        centroidLat /= largeSimilar.size();
        centroidLon /= largeSimilar.size();

        List<PaymentPoint> nearby = new ArrayList<>();
        for (PaymentPoint point : largeSimilar) {
            if (distanceKm(point.latitude, point.longitude, centroidLat, centroidLon) <= SAME_PLACE_KM) {
                nearby.add(point);
            }
        }

        if (nearby.size() < THRESHOLD || !amountsSimilar(nearby)) {
            return List.of();
        }

        return nearby;
    }

    private boolean isLargeRelativeToLimit(PaymentPoint point) {
        long limitBefore = point.limitBeforeGr();
        return limitBefore > 0 && point.amountGr >= MIN_LIMIT_RATIO * limitBefore;
    }

    private boolean amountsSimilar(List<PaymentPoint> points) {
        long minAmount = Long.MAX_VALUE;
        long maxAmount = Long.MIN_VALUE;
        for (PaymentPoint point : points) {
            minAmount = Math.min(minAmount, point.amountGr);
            maxAmount = Math.max(maxAmount, point.amountGr);
        }
        if (minAmount <= 0) {
            return false;
        }
        return maxAmount <= minAmount * (1.0 + MAX_AMOUNT_SPREAD);
    }

    private PaymentPoint toPoint(PaymentEvent event) {
        return new PaymentPoint(
            event.getUtcMsEpoch(),
            event.getLatitude(),
            event.getLongitude(),
            event.getAmountGr(),
            event.getRemainingLimitGr(),
            event.getLocalMsEpoch()
        );
    }

    private List<PaymentPoint> readHistory() {
        List<PaymentPoint> history = new ArrayList<>();
        try {
            if (historyState.get() != null) {
                for (PaymentPoint point : historyState.get()) {
                    history.add(point);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to read same-location history", e);
        }
        return history;
    }

    private void writeHistory(List<PaymentPoint> history) {
        try {
            historyState.update(history);
        } catch (Exception e) {
            throw new RuntimeException("Failed to update same-location history", e);
        }
    }

    private List<PaymentPoint> pruneHistory(List<PaymentPoint> history, long windowStart) {
        List<PaymentPoint> pruned = new ArrayList<>();
        for (PaymentPoint point : history) {
            if (point.utcMs >= windowStart) {
                pruned.add(point);
            }
        }
        return pruned;
    }

    private Set<Long> readAlerted() {
        Set<Long> alerted = new HashSet<>();
        try {
            if (alertedTimestampsState.get() != null) {
                for (Long timestamp : alertedTimestampsState.get()) {
                    alerted.add(timestamp);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to read burst alert state", e);
        }
        return alerted;
    }

    private void writeAlerted(Set<Long> alerted) {
        try {
            alertedTimestampsState.update(new ArrayList<>(alerted));
        } catch (Exception e) {
            throw new RuntimeException("Failed to update burst alert state", e);
        }
    }

    private Set<Long> pruneAlerted(Set<Long> alerted, long windowStart) {
        Set<Long> pruned = new HashSet<>();
        for (Long timestamp : alerted) {
            if (timestamp >= windowStart) {
                pruned.add(timestamp);
            }
        }
        return pruned;
    }

    private double distanceKm(double lat1, double lon1, double lat2, double lon2) {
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
