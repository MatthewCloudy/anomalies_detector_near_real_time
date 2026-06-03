package main.flink;

import main.model.Anomaly;
import main.model.AnomalyType;
import main.model.PaymentEvent;
import main.stats.CardStats;
import org.apache.flink.api.common.state.ListState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class HighFrequencyRule implements AnomalyRule {
    private static final long WINDOW_MS = 30 * 60_000L;
    private static final int THRESHOLD = 6;

    private final ListState<Long> transactionTimestampsState;

    public HighFrequencyRule(ListState<Long> transactionTimestampsState) {
        this.transactionTimestampsState = transactionTimestampsState;
    }

    @Override
    public List<Anomaly> detect(PaymentEvent event, CardStats stats) {
        List<Long> windowTimestamps = new ArrayList<>();
        long windowStart = event.getUtcMsEpoch() - WINDOW_MS;

        try {
            if (transactionTimestampsState.get() != null) {
                for (Long timestamp : transactionTimestampsState.get()) {
                    if (timestamp >= windowStart) {
                        windowTimestamps.add(timestamp);
                    }
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to read high frequency state", e);
        }

        windowTimestamps.add(event.getUtcMsEpoch());
        try {
            transactionTimestampsState.update(windowTimestamps);
        } catch (Exception e) {
            throw new RuntimeException("Failed to update high frequency state", e);
        }

        List<Anomaly> anomalies = new ArrayList<>();
        if (windowTimestamps.size() >= THRESHOLD) {
            anomalies.add(new Anomaly(
                event.getCardId(),
                event.getUserId(),
                event.getUtcMsEpoch(),
                System.currentTimeMillis(),
                new ArrayList<>(Arrays.asList(AnomalyType.HIGH_FREQUENCY)),
                "High frequency",
                windowTimestamps.size(),
                event.getAmountGr(),
                event.getRemainingLimitGr(),
                event.getLatitude(),
                event.getLongitude(),
                event.getLocalMsEpoch()
            ));
        }

        return anomalies;
    }
}
