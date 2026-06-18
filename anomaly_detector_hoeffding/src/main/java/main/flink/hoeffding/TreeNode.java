package main.flink.hoeffding;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class TreeNode implements Serializable {
    private static final long serialVersionUID = 1L;

    public int[] classCounts = new int[] {0, 0};
    public List<Instance> buffer = new ArrayList<>();

    public int splitFeatureIndex = -1;
    public double splitThreshold;
    public TreeNode left;
    public TreeNode right;

    public boolean isLeaf() {
        return left == null && right == null;
    }

    public int totalSamples() {
        return classCounts[0] + classCounts[1];
    }

    public int predictedClass(int minFraudVotes) {
        if (classCounts[1] < minFraudVotes) {
            return 0;
        }
        return classCounts[1] >= classCounts[0] ? 1 : 0;
    }
}
