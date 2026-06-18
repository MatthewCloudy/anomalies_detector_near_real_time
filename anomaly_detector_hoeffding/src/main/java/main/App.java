package main;

import main.config.HoeffdingConfig;
import main.flink.HoeffdingDetection;
import main.model.Anomaly;
import main.model.PaymentEvent;
import main.persistence.TreeModelStore;
import org.apache.flink.api.common.serialization.SimpleStringSchema;
import org.apache.flink.streaming.api.datastream.DataStream;
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;
import org.apache.flink.streaming.connectors.kafka.FlinkKafkaConsumer;
import org.apache.flink.streaming.connectors.kafka.FlinkKafkaProducer;

import java.util.Objects;
import java.util.Properties;

public class App {
    public static void main(String[] args) throws Exception {
        HoeffdingConfig config = HoeffdingConfig.fromEnvironment();

        if (config.isPredictMode() && !TreeModelStore.exists(config.modelPath)) {
            throw new IllegalStateException(
                "HOEFFDING_MODE=predict but model file not found at "
                    + config.modelPath
                    + ". Train first: HOEFFDING_MODE=train docker compose up -d --build psd_anomaly_detector"
            );
        }

        StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();
        env.setParallelism(1);

        Properties kafkaProperties = new Properties();
        kafkaProperties.setProperty("bootstrap.servers", "psd_kafka:9092");
        kafkaProperties.setProperty("group.id", "psd_anomaly_detector_hoeffding");

        FlinkKafkaConsumer<String> kafkaSource =
            new FlinkKafkaConsumer<>(config.sourceTopic, new SimpleStringSchema(), kafkaProperties);
        if (config.isTrainMode()) {
            kafkaSource.setStartFromEarliest();
        } else {
            kafkaSource.setStartFromLatest();
        }

        DataStream<String> rawStream = env.addSource(kafkaSource);

        DataStream<PaymentEvent> events = rawStream
            .map(PaymentEvent::fromJson)
            .filter(Objects::nonNull);

        DataStream<Anomaly> anomalies = events
            .keyBy(event -> 0L)
            .process(new HoeffdingDetection(config));

        if (config.isPredictMode()) {
            FlinkKafkaProducer<String> anomalySink = new FlinkKafkaProducer<>(
                "psd_anomalies",
                new SimpleStringSchema(),
                kafkaProperties
            );
            anomalies.map(Anomaly::toJson).addSink(anomalySink);
        }

        String jobName = config.isTrainMode()
            ? "PSD Hoeffding Detector (train)"
            : "PSD Hoeffding Detector (predict)";
        env.execute(jobName);
    }
}
