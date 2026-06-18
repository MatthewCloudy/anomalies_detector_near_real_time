package main.flink.window;

import main.model.Anomaly;
import main.model.AnomalyType;
import main.model.PaymentEvent;
import org.apache.flink.api.common.state.ListState;
import org.apache.flink.api.common.state.ListStateDescriptor;
import org.apache.flink.configuration.Configuration;
import org.apache.flink.streaming.api.functions.windowing.ProcessWindowFunction;
import org.apache.flink.streaming.api.windowing.windows.TimeWindow;
import org.apache.flink.util.Collector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SameLocationBurstWindowFunction
    extends ProcessWindowFunction<PaymentEvent, Anomaly, Long, TimeWindow> {

    private static final long WINDOW_MS = 24 * 3_600_000L;
    private static final int THRESHOLD = 8;
    private static final double SAME_PLACE_KM = 10.0;
    private static final double MIN_LIMIT_RATIO = 0.07;
    private static final double MAX_AMOUNT_SPREAD = 0.20;

    private transient ListState<Long> alertedTimestampsState;

    @Override
    public void open(Configuration parameters) {
        alertedTimestampsState = getRuntimeContext().getListState(
            new ListStateDescriptor<>("windowBurstAlertedUtcMs", Long.class)
        );
    }

    @Override
    public void process(
        Long cardId,
        Context context,
        Iterable<PaymentEvent> events,
        Collector<Anomaly> out
    ) throws Exception {
        List<PaymentEvent> inWindow = new ArrayList<>();
        for (PaymentEvent event : events) {
            inWindow.add(event);
        }
        if (inWindow.isEmpty()) {
            return;
        }

        List<PaymentEvent> burst = BurstClusterLogic.findCluster(
            inWindow,
            THRESHOLD,
            SAME_PLACE_KM,
            MIN_LIMIT_RATIO,
            MAX_AMOUNT_SPREAD
        );
        if (burst.size() < THRESHOLD) {
            return;
        }

        long pruneBefore = context.window().getEnd() - WINDOW_MS;
        Set<Long> alreadyAlerted = pruneAlerted(readAlerted(), pruneBefore);

        long detectedAt = System.currentTimeMillis();
        for (PaymentEvent point : burst) {
            long utcMs = point.getUtcMsEpoch();
            if (alreadyAlerted.contains(utcMs)) {
                continue;
            }

            out.collect(new Anomaly(
                cardId,
                point.getUserId(),
                utcMs,
                detectedAt,
                new ArrayList<>(Collections.singletonList(AnomalyType.WINDOW_SAME_LOCATION_BURST)),
                "Window same location burst",
                burst.size(),
                point.getAmountGr(),
                point.getRemainingLimitGr(),
                point.getLatitude(),
                point.getLongitude(),
                point.getLocalMsEpoch()
            ));
            alreadyAlerted.add(utcMs);
        }

        writeAlerted(alreadyAlerted);
    }

    private Set<Long> readAlerted() throws Exception {
        Set<Long> alerted = new HashSet<>();
        if (alertedTimestampsState.get() != null) {
            for (Long timestamp : alertedTimestampsState.get()) {
                alerted.add(timestamp);
            }
        }
        return alerted;
    }

    private void writeAlerted(Set<Long> alerted) throws Exception {
        alertedTimestampsState.update(new ArrayList<>(alerted));
    }

    private Set<Long> pruneAlerted(Set<Long> alerted, long pruneBefore) {
        Set<Long> pruned = new HashSet<>();
        for (Long timestamp : alerted) {
            if (timestamp >= pruneBefore) {
                pruned.add(timestamp);
            }
        }
        return pruned;
    }
}
