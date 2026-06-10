package main.flink;

import main.model.Anomaly;
import main.model.AnomalyType;
import main.model.PaymentEvent;
import main.stats.CardStats;
import org.apache.flink.api.common.state.ListState;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

public class HighAmountRule implements AnomalyRule {
    private static final int WINDOW_DAYS = 4;
    private static final int THRESHOLD_DAYS = 3;
    private static final long MIN_AMOUNT_GR = 75_000;

    private final ListState<Long> dayFlagsState;

    public HighAmountRule(ListState<Long> dayFlagsState) {
        this.dayFlagsState = dayFlagsState;
    }

    @Override
    public List<Anomaly> detect(PaymentEvent event, CardStats stats) {

        if (event.getAmountGr() <= event.getRemainingLimitGr() || event.getAmountGr() < MIN_AMOUNT_GR) {
            return List.of();
        }

        long dayEpoch = toDayEpoch(event.getUtcMsEpoch());

        List<Long> days = readDays();

        days.removeIf(d -> d < dayEpoch - (WINDOW_DAYS - 1));

        boolean alreadyPresent = false;
        for (Long d : days) {
            if (d == dayEpoch) {
                alreadyPresent = true;
                break;
            }
        }

        if (!alreadyPresent) {
            days.add(dayEpoch);
        }

        writeDays(days);

        if (days.size() < THRESHOLD_DAYS) {
            return List.of();
        }

        return List.of(
            new Anomaly(
                event.getCardId(),
                event.getUserId(),
                event.getUtcMsEpoch(),
                System.currentTimeMillis(),
                new ArrayList<>(Collections.singletonList(AnomalyType.HIGH_AMOUNT)),
                "High amount",
                days.size(),
                event.getAmountGr(),
                event.getRemainingLimitGr(),
                event.getLatitude(),
                event.getLongitude(),
                event.getLocalMsEpoch()
            )
        );
    }

    private long toDayEpoch(long utcMs) {
        LocalDate day = Instant.ofEpochMilli(utcMs)
            .atZone(ZoneOffset.UTC)
            .toLocalDate();

        return day.toEpochDay();
    }

    private List<Long> readDays() {
        List<Long> result = new ArrayList<>();

        try {
            Iterable<Long> state = dayFlagsState.get();
            if (state != null) {
                state.forEach(result::add);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to read day flags", e);
        }

        return result;
    }

    private void writeDays(List<Long> days) {
        try {
            dayFlagsState.update(days);
        } catch (Exception e) {
            throw new RuntimeException("Failed to write day flags", e);
        }
    }
}