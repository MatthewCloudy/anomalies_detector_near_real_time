package main.flink;

import main.model.Anomaly;
import main.model.PaymentEvent;
import main.stats.CardStats;
import org.apache.flink.api.common.state.ListState;
import org.apache.flink.api.common.state.ListStateDescriptor;
import org.apache.flink.api.common.state.ValueState;
import org.apache.flink.api.common.state.ValueStateDescriptor;
import org.apache.flink.configuration.Configuration;
import org.apache.flink.streaming.api.functions.KeyedProcessFunction;
import org.apache.flink.util.Collector;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class AnomalyDetection extends KeyedProcessFunction<Long, PaymentEvent, Anomaly> {
    private ValueState<CardStats> cardStatsState;
    private ListState<Long> dayFlagsState;
    private ListState<Long> transactionTimestampsState;
    private ListState<PaymentPoint> sameLocationHistoryState;
    private ListState<Long> burstAlertedTimestampsState;
    private List<AnomalyRule> rules;

    @Override
    public void open(Configuration parameters) throws Exception {
        // Initialize state for card statistics
        ValueStateDescriptor<CardStats> descriptor = 
            new ValueStateDescriptor<>("cardStats", CardStats.class);
        cardStatsState = getRuntimeContext().getState(descriptor);

        ListStateDescriptor<Long> dayFlagsDescriptor =
            new ListStateDescriptor<>("dayFlags", Long.class);
        dayFlagsState = getRuntimeContext().getListState(dayFlagsDescriptor);

        ListStateDescriptor<Long> timestampsDescriptor =
            new ListStateDescriptor<>("transactionTimestamps", Long.class);
        transactionTimestampsState = getRuntimeContext().getListState(timestampsDescriptor);

        ListStateDescriptor<PaymentPoint> sameLocationDescriptor =
            new ListStateDescriptor<>("sameLocationHistory", PaymentPoint.class);
        sameLocationHistoryState = getRuntimeContext().getListState(sameLocationDescriptor);

        ListStateDescriptor<Long> burstAlertedDescriptor =
            new ListStateDescriptor<>("burstAlertedTimestamps", Long.class);
        burstAlertedTimestampsState = getRuntimeContext().getListState(burstAlertedDescriptor);

        rules = Arrays.asList(
            new HighAmountRule(dayFlagsState),
            new LocationShiftRule(),
            new HighFrequencyRule(transactionTimestampsState),
            new SameLocationBurstRule(sameLocationHistoryState, burstAlertedTimestampsState)
        );
    }

    @Override
    public void processElement(PaymentEvent event, Context ctx, Collector<Anomaly> out) throws Exception {
        // Get or create card statistics
        CardStats cardStats = cardStatsState.value();
        if (cardStats == null) {
            cardStats = new CardStats(event.getCardId(), event.getUserId());
        }

        // Detect anomalies using rule implementations
        List<Anomaly> detectedAnomalies = new ArrayList<>();
        for (AnomalyRule rule : rules) {
            detectedAnomalies.addAll(rule.detect(event, cardStats));
        }

        // Update card statistics after detection
        cardStats.update(event);
        cardStatsState.update(cardStats);

        // Emit all detected anomalies
        for (Anomaly anomaly : detectedAnomalies) {
            out.collect(anomaly);
        }
    }

}
