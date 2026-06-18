package main.flink.hoeffding;

import java.io.Serializable;

public final class Instance implements Serializable {
    private static final long serialVersionUID = 1L;

    public final double[] features;
    public final int label;

    public Instance(double[] features, int label) {
        this.features = features;
        this.label = label;
    }
}
