package main.flink;

import main.model.Anomaly;
import main.model.PaymentEvent;
import main.stats.CardStats;

import java.util.List;

public interface AnomalyRule {
    List<Anomaly> detect(PaymentEvent event, CardStats stats);
}