package main.flink.window;

import main.model.Anomaly;
import main.model.PaymentEvent;
import org.apache.flink.api.common.eventtime.WatermarkStrategy;
import org.apache.flink.streaming.api.datastream.DataStream;
import org.apache.flink.streaming.api.windowing.assigners.SlidingEventTimeWindows;
import org.apache.flink.streaming.api.windowing.time.Time;

import java.time.Duration;

public final class WindowedAnomalyDetection {
    private static final Duration OUT_OF_ORDERNESS = Duration.ofMinutes(5);
    private static final Time WINDOW_SIZE = Time.hours(24);
    private static final Time WINDOW_SLIDE = Time.hours(1);

    private WindowedAnomalyDetection() {}

    public static DataStream<Anomaly> apply(DataStream<PaymentEvent> events) {
        return events
            .assignTimestampsAndWatermarks(
                WatermarkStrategy
                    .<PaymentEvent>forBoundedOutOfOrderness(OUT_OF_ORDERNESS)
                    .withTimestampAssigner((event, timestamp) -> event.getUtcMsEpoch())
            )
            .keyBy(PaymentEvent::getCardId)
            .window(SlidingEventTimeWindows.of(WINDOW_SIZE, WINDOW_SLIDE))
            .process(new SameLocationBurstWindowFunction());
    }
}
