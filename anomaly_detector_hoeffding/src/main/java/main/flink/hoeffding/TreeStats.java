package main.flink.hoeffding;

public class TreeStats {
    public long samplesTrained;
    public int nodeCount;
    public int leafCount;
    public int maxDepth;
    public long okSamplesInTree;
    public long fraudSamplesInTree;
    public long savedAtUtcMs;

    public static TreeStats fromTree(HoeffdingTree tree) {
        TreeStats stats = new TreeStats();
        stats.samplesTrained = tree.getSamplesTrained();
        stats.savedAtUtcMs = System.currentTimeMillis();

        TreeNode root = tree.getRoot();
        if (root != null) {
            stats.nodeCount = TreeMetrics.countNodes(root);
            stats.leafCount = TreeMetrics.countLeaves(root);
            stats.maxDepth = TreeMetrics.maxDepth(root, 0);
            TreeMetrics.accumulateLeafCounts(root, stats);
        }
        return stats;
    }
}
