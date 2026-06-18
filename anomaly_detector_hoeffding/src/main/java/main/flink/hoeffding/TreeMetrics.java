package main.flink.hoeffding;

public final class TreeMetrics {
    private TreeMetrics() {}

    public static int countNodes(TreeNode node) {
        if (node == null) {
            return 0;
        }
        return 1 + countNodes(node.left) + countNodes(node.right);
    }

    public static int countLeaves(TreeNode node) {
        if (node == null) {
            return 0;
        }
        if (node.isLeaf()) {
            return 1;
        }
        return countLeaves(node.left) + countLeaves(node.right);
    }

    public static int maxDepth(TreeNode node, int depth) {
        if (node == null) {
            return depth;
        }
        if (node.isLeaf()) {
            return depth + 1;
        }
        return Math.max(maxDepth(node.left, depth + 1), maxDepth(node.right, depth + 1));
    }

    public static void accumulateLeafCounts(TreeNode node, TreeStats stats) {
        if (node == null) {
            return;
        }
        if (node.isLeaf()) {
            stats.okSamplesInTree += node.classCounts[0];
            stats.fraudSamplesInTree += node.classCounts[1];
            return;
        }
        accumulateLeafCounts(node.left, stats);
        accumulateLeafCounts(node.right, stats);
    }
}
