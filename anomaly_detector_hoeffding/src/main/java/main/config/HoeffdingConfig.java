package main.config;

import java.io.Serializable;

public final class HoeffdingConfig implements Serializable {
    private static final long serialVersionUID = 1L;
    public final String mode;
    public final String sourceTopic;
    public final String modelPath;
    public final String statsPath;
    public final int minSamplesBeforeSplit;
    public final double delta;
    public final int maxBufferSize;
    public final long saveEverySamples;
    public final long stateUpdateEverySamples;
    public final double splitMarginFactor;
    public final int minFraudVotes;

    private HoeffdingConfig(
        String mode,
        String sourceTopic,
        String modelPath,
        String statsPath,
        int minSamplesBeforeSplit,
        double delta,
        int maxBufferSize,
        long saveEverySamples,
        long stateUpdateEverySamples,
        double splitMarginFactor,
        int minFraudVotes
    ) {
        this.mode = mode;
        this.sourceTopic = sourceTopic;
        this.modelPath = modelPath;
        this.statsPath = statsPath;
        this.minSamplesBeforeSplit = minSamplesBeforeSplit;
        this.delta = delta;
        this.maxBufferSize = maxBufferSize;
        this.saveEverySamples = saveEverySamples;
        this.stateUpdateEverySamples = stateUpdateEverySamples;
        this.splitMarginFactor = splitMarginFactor;
        this.minFraudVotes = minFraudVotes;
    }

    public static HoeffdingConfig fromEnvironment() {
        String mode = System.getenv().getOrDefault("HOEFFDING_MODE", "predict").trim().toLowerCase();
        if (!mode.equals("train") && !mode.equals("predict")) {
            throw new IllegalArgumentException("HOEFFDING_MODE must be 'train' or 'predict', got: " + mode);
        }

        String defaultTopic = mode.equals("train") ? "psd_visualizer" : "psd_analyzer";
        String sourceTopic = System.getenv().getOrDefault("HOEFFDING_SOURCE_TOPIC", defaultTopic);

        return new HoeffdingConfig(
            mode,
            sourceTopic,
            System.getenv().getOrDefault("HOEFFDING_MODEL_PATH", "/data/hoeffding_tree.bin"),
            System.getenv().getOrDefault("HOEFFDING_STATS_PATH", "/data/hoeffding_tree.stats.json"),
            parseInt("HOEFFDING_MIN_SAMPLES", 100),
            parseDouble("HOEFFDING_DELTA", 0.85),
            parseInt("HOEFFDING_MAX_BUFFER", 400),
            parseLong("HOEFFDING_SAVE_EVERY", 100_000L),
            parseLong("HOEFFDING_STATE_EVERY", 100_000L),
            parseDouble("HOEFFDING_SPLIT_MARGIN", 0.04),
            parseInt("HOEFFDING_MIN_FRAUD_VOTES", 5)
        );
    }

    public boolean isTrainMode() {
        return "train".equals(mode);
    }

    public boolean isPredictMode() {
        return "predict".equals(mode);
    }

    private static int parseInt(String key, int defaultValue) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return Integer.parseInt(value);
    }

    private static long parseLong(String key, long defaultValue) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return Long.parseLong(value);
    }

    private static double parseDouble(String key, double defaultValue) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return Double.parseDouble(value);
    }
}
