package main.persistence;

import com.fasterxml.jackson.databind.ObjectMapper;
import main.flink.hoeffding.HoeffdingTree;
import main.flink.hoeffding.TreeStats;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public final class TreeModelStore {
    private static final Logger LOGGER = LoggerFactory.getLogger(TreeModelStore.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private TreeModelStore() {}

    public static boolean exists(String modelPath) {
        return Files.exists(Path.of(modelPath));
    }

    public static void save(HoeffdingTree tree, String modelPath, String statsPath) throws IOException {
        Path model = Path.of(modelPath);
        Path stats = Path.of(statsPath);
        Files.createDirectories(model.getParent());

        try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(model))) {
            output.writeObject(tree);
        }

        TreeStats treeStats = TreeStats.fromTree(tree);
        MAPPER.writerWithDefaultPrettyPrinter().writeValue(stats.toFile(), treeStats);

        LOGGER.info(
            "Saved Hoeffding model to {} (nodes={}, leaves={}, depth={}, samples={})",
            modelPath,
            treeStats.nodeCount,
            treeStats.leafCount,
            treeStats.maxDepth,
            treeStats.samplesTrained
        );
    }

    public static HoeffdingTree load(String modelPath) throws IOException, ClassNotFoundException {
        Path model = Path.of(modelPath);
        if (!Files.exists(model)) {
            throw new IOException("Model file not found: " + modelPath);
        }

        try (ObjectInputStream input = new ObjectInputStream(Files.newInputStream(model))) {
            HoeffdingTree tree = (HoeffdingTree) input.readObject();
            TreeStats stats = TreeStats.fromTree(tree);
            LOGGER.info(
                "Loaded Hoeffding model from {} (nodes={}, leaves={}, depth={}, samples={})",
                modelPath,
                stats.nodeCount,
                stats.leafCount,
                stats.maxDepth,
                stats.samplesTrained
            );
            return tree;
        }
    }
}
