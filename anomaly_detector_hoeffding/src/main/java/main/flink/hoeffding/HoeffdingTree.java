package main.flink.hoeffding;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class HoeffdingTree implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int minSamplesBeforeSplit;
    private final double delta;
    private final int maxBufferSize;
    private final double splitMarginFactor;
    private final int minFraudVotes;

    private TreeNode root = new TreeNode();
    private long samplesTrained;

    public HoeffdingTree(
        int minSamplesBeforeSplit,
        double delta,
        int maxBufferSize,
        double splitMarginFactor,
        int minFraudVotes
    ) {
        this.minSamplesBeforeSplit = minSamplesBeforeSplit;
        this.delta = delta;
        this.maxBufferSize = maxBufferSize;
        this.splitMarginFactor = splitMarginFactor;
        this.minFraudVotes = minFraudVotes;
    }

    public void train(Instance instance) {
        samplesTrained++;
        trainNode(root, instance);
    }

    public int predict(double[] features) {
        TreeNode node = root;
        while (!node.isLeaf()) {
            if (features[node.splitFeatureIndex] <= node.splitThreshold) {
                node = node.left;
            } else {
                node = node.right;
            }
        }
        return node.predictedClass(minFraudVotes);
    }

    public long getSamplesTrained() {
        return samplesTrained;
    }

    public TreeNode getRoot() {
        return root;
    }

    private void trainNode(TreeNode node, Instance instance) {
        node.classCounts[instance.label]++;
        if (node.isLeaf()) {
            appendToBuffer(node, instance);
            trySplit(node);
            return;
        }

        if (instance.features[node.splitFeatureIndex] <= node.splitThreshold) {
            trainNode(node.left, instance);
        } else {
            trainNode(node.right, instance);
        }
    }

    private void appendToBuffer(TreeNode node, Instance instance) {
        if (node.buffer.size() < maxBufferSize) {
            node.buffer.add(instance);
            return;
        }
        int slot = (node.totalSamples() - 1) % maxBufferSize;
        node.buffer.set(slot, instance);
    }

    private void trySplit(TreeNode node) {
        int n = node.totalSamples();
        if (n < minSamplesBeforeSplit || node.buffer.size() < minSamplesBeforeSplit) {
            return;
        }

        SplitCandidate best = null;
        SplitCandidate secondBest = null;

        for (int featureIndex = 0; featureIndex < FeatureExtractor.FEATURE_COUNT; featureIndex++) {
            List<Double> thresholds = candidateThresholds(node.buffer, featureIndex);
            for (double threshold : thresholds) {
                SplitCandidate candidate = evaluateSplit(node, node.buffer, featureIndex, threshold);
                if (candidate == null) {
                    continue;
                }
                if (best == null || candidate.gain > best.gain) {
                    secondBest = best;
                    best = candidate;
                } else if (secondBest == null || candidate.gain > secondBest.gain) {
                    secondBest = candidate;
                }
            }
        }

        if (best == null) {
            return;
        }

        if (best.gain <= 0.0) {
            return;
        }

        double required = hoeffdingEpsilon(n) * splitMarginFactor;
        double secondGain = secondBest == null ? 0.0 : secondBest.gain;
        if (secondBest != null) {
            if (secondGain > best.gain) {
                return;
            }
            double margin = best.gain - secondGain;
            if (margin > 1e-12 && margin < required) {
                return;
            }
        }

        applySplit(node, best);
    }

    private static List<Double> candidateThresholds(List<Instance> buffer, int featureIndex) {
        List<Double> values = new ArrayList<>();
        for (Instance instance : buffer) {
            values.add(instance.features[featureIndex]);
        }
        values.sort(Double::compareTo);

        List<Double> thresholds = new ArrayList<>();
        for (int i = 1; i < values.size(); i++) {
            double left = values.get(i - 1);
            double right = values.get(i);
            if (left < right) {
                thresholds.add((left + right) / 2.0);
            }
        }
        return thresholds;
    }

    private SplitCandidate evaluateSplit(TreeNode node, List<Instance> buffer, int featureIndex, double threshold) {
        int[] leftCounts = new int[] {0, 0};
        int[] rightCounts = new int[] {0, 0};

        for (Instance instance : buffer) {
            if (instance.features[featureIndex] <= threshold) {
                leftCounts[instance.label]++;
            } else {
                rightCounts[instance.label]++;
            }
        }

        int leftTotal = leftCounts[0] + leftCounts[1];
        int rightTotal = rightCounts[0] + rightCounts[1];
        if (leftTotal == 0 || rightTotal == 0) {
            return null;
        }

        int bufferSize = buffer.size();
        int parentTotal = node.totalSamples();
        if (bufferSize == 0 || parentTotal == 0) {
            return null;
        }

        double parentGini = gini(node.classCounts[0], node.classCounts[1], parentTotal);
        double leftGini = gini(leftCounts[0], leftCounts[1], leftTotal);
        double rightGini = gini(rightCounts[0], rightCounts[1], rightTotal);
        double leftWeight = leftTotal / (double) bufferSize;
        double rightWeight = rightTotal / (double) bufferSize;
        double gain = parentGini - (leftWeight * leftGini + rightWeight * rightGini);

        return new SplitCandidate(featureIndex, threshold, gain);
    }

    private void applySplit(TreeNode node, SplitCandidate candidate) {
        node.splitFeatureIndex = candidate.featureIndex;
        node.splitThreshold = candidate.threshold;
        node.left = new TreeNode();
        node.right = new TreeNode();

        for (Instance instance : node.buffer) {
            if (instance.features[candidate.featureIndex] <= candidate.threshold) {
                trainNode(node.left, instance);
            } else {
                trainNode(node.right, instance);
            }
        }

        node.buffer = new ArrayList<>();
    }

    /** Gini impurity for binary classes. */
    private static double gini(int okCount, int fraudCount, int total) {
        if (total == 0) {
            return 0.0;
        }
        double pOk = okCount / (double) total;
        double pFraud = fraudCount / (double) total;
        return 1.0 - (pOk * pOk + pFraud * pFraud);
    }

    /**
     * Chernoff-Hoeffding bound (Gini gain range R = 1).
     * epsilon = sqrt(ln(1/delta) / (2n))
     */
    private double hoeffdingEpsilon(int n) {
        if (delta <= 0.0 || delta >= 1.0) {
            return 0.0;
        }
        return Math.sqrt(Math.log(1.0 / delta) / (2.0 * n));
    }

    private static final class SplitCandidate {
        final int featureIndex;
        final double threshold;
        final double gain;

        SplitCandidate(int featureIndex, double threshold, double gain) {
            this.featureIndex = featureIndex;
            this.threshold = threshold;
            this.gain = gain;
        }
    }
}
