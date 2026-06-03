package main.flink;

import java.io.Serializable;

public class PaymentPoint implements Serializable {
    public long utcMs;
    public double latitude;
    public double longitude;
    public long amountGr;
    public long remainingLimitGr;
    public long localMsEpoch;

    public PaymentPoint() {}

    public PaymentPoint(
        long utcMs,
        double latitude,
        double longitude,
        long amountGr,
        long remainingLimitGr,
        long localMsEpoch
    ) {
        this.utcMs = utcMs;
        this.latitude = latitude;
        this.longitude = longitude;
        this.amountGr = amountGr;
        this.remainingLimitGr = remainingLimitGr;
        this.localMsEpoch = localMsEpoch;
    }

    public long limitBeforeGr() {
        return amountGr + remainingLimitGr;
    }
}
