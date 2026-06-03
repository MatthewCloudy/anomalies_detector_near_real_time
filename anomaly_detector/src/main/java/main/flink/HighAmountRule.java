package main.flink;

import main.model.Anomaly;
import main.model.AnomalyType;
import main.model.PaymentEvent;
import main.stats.CardStats;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class HighAmountRule implements AnomalyRule {
    /** Minimalna liczba transakcji na karcie, zanim statystyka kwot ma sens. */
    private static final int THRESHOLD_COUNT = 25;
    /** Odchylenie od średniej (z-score); wyżej = mniej fałszywych alarmów. */
    private static final double THRESHOLD_STD_DEV = 5.0;
    /** Kwota musi też przekroczyć średnią co najmniej tyle razy (nie sam outlier statystyczny). */
    private static final double MIN_AMOUNT_TO_MEAN_RATIO = 4.0;
    /** Ignoruj mikro-transakcje przy ocenie outliera kwoty. */
    private static final long MIN_AMOUNT_GR = 50_000;

    @Override
    public List<Anomaly> detect(PaymentEvent event, CardStats stats) {
        List<Anomaly> anomalies = new ArrayList<>();

        if (stats.getCount() < THRESHOLD_COUNT) {
            return anomalies;
        }

        if (event.getAmountGr() < MIN_AMOUNT_GR) {
            return anomalies;
        }

        double stdDev = stats.getStdDevAmountGr();
        if (stdDev == 0.0) {
            return anomalies;
        }

        double mean = stats.getAverageAmountGr();
        if (mean <= 0.0 || event.getAmountGr() < mean * MIN_AMOUNT_TO_MEAN_RATIO) {
            return anomalies;
        }

        double zScore = (event.getAmountGr() - mean) / stdDev;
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
}