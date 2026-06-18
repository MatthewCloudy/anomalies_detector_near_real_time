package main.flink;

import main.config.HoeffdingConfig;
import main.flink.hoeffding.FeatureExtractor;
import main.flink.hoeffding.HoeffdingTree;
import main.flink.hoeffding.Instance;
import main.flink.hoeffding.LastPaymentContext;
import main.flink.hoeffding.TreeStats;
import main.model.Anomaly;
import main.model.AnomalyType;
import main.model.PaymentEvent;
import main.persistence.TreeModelStore;
import org.apache.flink.api.common.state.MapState;
import org.apache.flink.api.common.state.MapStateDescriptor;
import org.apache.flink.api.common.state.ValueState;
import org.apache.flink.api.common.state.ValueStateDescriptor;
import org.apache.flink.configuration.Configuration;
import org.apache.flink.streaming.api.functions.KeyedProcessFunction;
import org.apache.flink.util.Collector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;

public class HoeffdingDetection extends KeyedProcessFunction<Long, PaymentEvent, Anomaly> {
    private static final Logger LOGGER = LoggerFactory.getLogger(HoeffdingDetection.class);

    private final HoeffdingConfig config;

    private transient ValueState<HoeffdingTree> treeState;
    private transient MapState<Long, LastPaymentContext> lastPaymentState;
    private transient HoeffdingTree cachedTree;

    public HoeffdingDetection(HoeffdingConfig config) {
        this.config = config;
    }

    @Override
    public void open(Configuration parameters) throws Exception {
        treeState = getRuntimeContext().getState(
            new ValueStateDescriptor<>("hoeffdingTree", HoeffdingTree.class)
        );
        lastPaymentState = getRuntimeContext().getMapState(
            new MapStateDescriptor<>("lastPaymentByCard", Long.class, LastPaymentContext.class)
        );

        if (config.isTrainMode()) {
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                if (cachedTree == null) {
                    return;
                }
                try {
                    TreeModelStore.save(cachedTree, config.modelPath, config.statsPath);
                    LOGGER.info("HOEFFDING shutdown hook: model saved to {}", config.modelPath);
                } catch (Exception e) {
                    LOGGER.warn("HOEFFDING shutdown hook: failed to save model", e);
                }
            }, "hoeffding-model-shutdown-save"));
        }
    }

    private HoeffdingTree ensureTree() throws Exception {
        if (cachedTree != null) {
            return cachedTree;
        }

        HoeffdingTree tree = treeState.value();
        if (tree == null) {
            if (config.isPredictMode()) {
                tree = TreeModelStore.load(config.modelPath);
            } else {
                tree = new HoeffdingTree(
                    config.minSamplesBeforeSplit,
                    config.delta,
                    config.maxBufferSize,
                    config.splitMarginFactor,
                    config.minFraudVotes
                );
            }
            treeState.update(tree);
            logTreeStats("opened", tree);
        }
        cachedTree = tree;
        return tree;
    }

    @Override
    public void processElement(PaymentEvent event, Context ctx, Collector<Anomaly> out) throws Exception {
        HoeffdingTree tree = ensureTree();
        LastPaymentContext last = lastPaymentState.get(event.getCardId());
        double[] features = FeatureExtractor.extract(event, last);

        if (config.isPredictMode()) {
            int predicted = tree.predict(features);
            if (predicted == 1) {
                out.collect(new Anomaly(
                    event.getCardId(),
                    event.getUserId(),
                    event.getUtcMsEpoch(),
                    System.currentTimeMillis(),
                    new ArrayList<>(Collections.singletonList(AnomalyType.HOEFFDING_TREE)),
                    "Hoeffding tree",
                    1.0,
                    event.getAmountGr(),
                    event.getRemainingLimitGr(),
                    event.getLatitude(),
                    event.getLongitude(),
                    event.getLocalMsEpoch()
                ));
            }
        } else {
            tree.train(new Instance(features, label(event)));
            cachedTree = tree;

            long samplesTrained = tree.getSamplesTrained();
            if (samplesTrained % config.stateUpdateEverySamples == 0) {
                treeState.update(tree);
            }

            if (samplesTrained % config.saveEverySamples == 0) {
                saveModel(tree);
                logTreeStats("training progress", tree);
            }
        }

        lastPaymentState.put(
            event.getCardId(),
            new LastPaymentContext(event.getUtcMsEpoch(), event.getLatitude(), event.getLongitude())
        );
    }

    private static int label(PaymentEvent event) {
        return event.isLabeledFraud() ? 1 : 0;
    }

    @Override
    public void close() {
        // Keyed state is not available here; train mode relies on periodic saves and shutdown hook.
    }

    private void saveModel(HoeffdingTree tree) throws Exception {
        TreeModelStore.save(tree, config.modelPath, config.statsPath);
    }

    private void logTreeStats(String phase, HoeffdingTree tree) {
        TreeStats stats = TreeStats.fromTree(tree);
        LOGGER.info(
            "HOEFFDING {}: samples={}, nodes={}, leaves={}, depth={}, okInLeaves={}, fraudInLeaves={}",
            phase,
            stats.samplesTrained,
            stats.nodeCount,
            stats.leafCount,
            stats.maxDepth,
            stats.okSamplesInTree,
            stats.fraudSamplesInTree
        );
    }
}
