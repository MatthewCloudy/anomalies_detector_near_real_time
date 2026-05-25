package main.flink;

import main.model.Anomaly;
import main.model.AnomalyType;
import main.model.PaymentEvent;
import main.stats.CardStats;
import org.apache.flink.api.common.state.ValueState;
import org.apache.flink.api.common.state.ValueStateDescriptor;
import org.apache.flink.configuration.Configuration;
import org.apache.flink.streaming.api.functions.KeyedProcessFunction;
import org.apache.flink.util.Collector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AnomalyDetection extends KeyedProcessFunction<Long, PaymentEvent, Anomaly> {
    private static final double THRESHOLD_STD_DEV = 3.0;
    private static final int THRESHOLD_COUNT = 10;

    private ValueState<CardStats> cardStatsState;

    @Override
    public void open(Configuration parameters) throws Exception {
        // Initialize state for card statistics
        ValueStateDescriptor<CardStats> descriptor = 
            new ValueStateDescriptor<>("cardStats", CardStats.class);
        cardStatsState = getRuntimeContext().getState(descriptor);
    }

    @Override
    public void processElement(PaymentEvent event, Context ctx, Collector<Anomaly> out) throws Exception {
        // Get or create card statistics
        CardStats cardStats = cardStatsState.value();
        if (cardStats == null) {
            cardStats = new CardStats(event.getCardId(), event.getUserId());
        }

        // Detect anomalies using various rules
        List<Anomaly> detectedAnomalies = new ArrayList<>();
        
        detectedAnomalies.addAll(detectHighAmount(event, cardStats));
        // detectedAnomalies.addAll(detectLocationShift(event, cardStats));
        // detectedAnomalies.addAll(detectHighFrequency(event, cardStats));

        // Update card statistics after detection
        cardStats.update(event);
        cardStatsState.update(cardStats);

        // Emit all detected anomalies
        for (Anomaly anomaly : detectedAnomalies) {
            out.collect(anomaly);
        }
    }

    private List<Anomaly> detectHighAmount(PaymentEvent event, CardStats stats) {
        List<Anomaly> anomalies = new ArrayList<>();
        if (stats.getCount() < THRESHOLD_COUNT) {
            return anomalies;
        }
        double stdDev = stats.getStdDevAmountGr();
        if (stdDev == 0) {
            return anomalies;
        }
        double zScore = (event.getAmountGr() - stats.getAverageAmountGr()) / stdDev;
        if (zScore > THRESHOLD_STD_DEV) {
            anomalies.add(new Anomaly(
                event.getCardId(),
                event.getUserId(),
                event.getUtcMsEpoch(),
                System.currentTimeMillis(),
                new ArrayList<>(Collections.singletonList(AnomalyType.HIGH_AMOUNT)),
                "High amount",
                zScore,
                event.getAmountGr(),
                event.getRemainingLimitGr(),
                event.getLatitude(),
                event.getLongitude(),
                event.getLocalMsEpoch()
            ));
        }
        return anomalies;
    }
    // private List<Anomaly> detectLocationShift(PaymentEvent event, CardStats stats) { ... }
    // private List<Anomaly> detectHighFrequency(PaymentEvent event, CardStats stats) { ... }
}
