package main.flink.hoeffding;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class HoeffdingTreeTest {
  @Test
  public void learnsHighAmountAsFraud() {
    HoeffdingTree tree = new HoeffdingTree(30, 0.99, 300, 0.01, 1);

    for (int i = 0; i < 400; i++) {
      tree.train(new Instance(okSample(i), 0));
    }
    for (int i = 0; i < 400; i++) {
      tree.train(new Instance(fraudSample(i), 1));
    }

    assertEquals(1, tree.predict(fraudSample(0)));
    assertEquals(800, tree.getSamplesTrained());
    assertTrue(TreeMetrics.maxDepth(tree.getRoot(), 0) > 1);
    assertTrue(TreeMetrics.countLeaves(tree.getRoot()) > 1);
  }

  @Test
  public void productionParamsStayCompactOnImbalancedStream() {
    HoeffdingTree tree = new HoeffdingTree(100, 0.85, 400, 0.04, 5);

    for (int i = 0; i < 30000; i++) {
      tree.train(new Instance(okSample(i), 0));
      if (i % 40 == 0) {
        tree.train(new Instance(fraudSample(i), 1));
      }
    }

    int nodes = TreeMetrics.countNodes(tree.getRoot());
    int depth = TreeMetrics.maxDepth(tree.getRoot(), 0);
    assertTrue("nodes=" + nodes + " depth=" + depth, nodes >= 3);
    assertTrue("nodes=" + nodes, nodes <= 80);
    assertTrue("depth=" + depth, depth <= 12);
  }

  private static double[] okSample(int i) {
    return new double[] {
        80 + (i % 120),
        0.02 + (i % 50) / 1000.0,
        8 + (i % 12),
        52.0 + (i % 7) * 0.01,
        21.0 + (i % 5) * 0.01,
        30 + (i % 90),
        0.5 + (i % 20) * 0.1
    };
  }

  private static double[] fraudSample(int i) {
    return new double[] {
        40000 + (i % 5000),
        0.08 + (i % 10) / 1000.0,
        14,
        52.1,
        21.1,
        5 + (i % 15),
        0.1 + (i % 5) * 0.05
    };
  }
}
