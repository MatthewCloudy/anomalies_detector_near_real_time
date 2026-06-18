package main.flink.hoeffding;

import java.io.Serializable;

public class LastPaymentContext implements Serializable {
    private static final long serialVersionUID = 1L;

    public long utcMsEpoch;
    public double latitude;
    public double longitude;

    public LastPaymentContext() {}

    public LastPaymentContext(long utcMsEpoch, double latitude, double longitude) {
        this.utcMsEpoch = utcMsEpoch;
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
