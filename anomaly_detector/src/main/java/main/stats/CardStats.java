package main.stats;

import main.model.PaymentEvent;

import java.io.Serializable;

public class CardStats implements Serializable {
    private long cardId;
    private long userId;
    private long count;
    private double meanAmountGr;
    private double m2AmountGr;
    private double lastLatitude;
    private double lastLongitude;
    private long lastUtcMsEpoch;

    public CardStats() {}

    public CardStats(long cardId, long userId) {
        this.cardId = cardId;
        this.userId = userId;
        this.count = 0;
        this.meanAmountGr = 0.0;
        this.m2AmountGr = 0.0;
        this.lastLatitude = 0.0;
        this.lastLongitude = 0.0;
        this.lastUtcMsEpoch = 0;
    }

    public void update(PaymentEvent event) {
        updateAmount(event.getAmountGr());
        lastLatitude = event.getLatitude();
        lastLongitude = event.getLongitude();
        lastUtcMsEpoch = event.getUtcMsEpoch();
    }

    private void updateAmount(long amountGr) {
        count++;
        double x = amountGr;
        double delta = x - meanAmountGr;
        meanAmountGr += delta / count;
        double delta2 = x - meanAmountGr;
        m2AmountGr += delta * delta2;
    }

    public double getAverageAmountGr() {
        return meanAmountGr;
    }

    public double getVarianceAmountGr() {
        if (count == 0) return 0;
        return m2AmountGr / count;
    }

    public double getStdDevAmountGr() {
        return Math.sqrt(getVarianceAmountGr());
    }

    public long getCardId() {
        return cardId;
    }

    public long getUserId() {
        return userId;
    }

    public long getCount() {
        return count;
    }

    public double getLastLatitude() {
        return lastLatitude;
    }

    public double getLastLongitude() {
        return lastLongitude;
    }

    public long getLastUtcMsEpoch() {
        return lastUtcMsEpoch;
    }
}
