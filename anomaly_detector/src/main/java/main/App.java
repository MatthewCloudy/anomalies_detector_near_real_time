package main;

import main.flink.AnomalyDetection;
import main.model.Anomaly;
import main.model.PaymentEvent;
import org.apache.flink.api.common.serialization.SimpleStringSchema;
import org.apache.flink.streaming.api.datastream.DataStream;
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;
import org.apache.flink.streaming.connectors.kafka.FlinkKafkaConsumer;
import org.apache.flink.streaming.connectors.kafka.FlinkKafkaProducer;

import java.util.Objects;
import java.util.Properties;

public class App {
    public static void main(String[] args) throws Exception {
        // Flink environment
        StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();
        env.setParallelism(1);

        // Kafka configuration
        Properties kafkaProperties = new Properties();
        kafkaProperties.setProperty("bootstrap.servers", "psd_kafka:9092");
        kafkaProperties.setProperty("group.id", "psd_anomaly_detector");

        // Kafka source: read raw JSON events from psd_analyzer
        FlinkKafkaConsumer<String> kafkaSource =
            new FlinkKafkaConsumer<>("psd_analyzer", new SimpleStringSchema(), kafkaProperties);
        kafkaSource.setStartFromEarliest();

        DataStream<String> rawStream = env.addSource(kafkaSource);

        // JSON parsing to event objects
        DataStream<PaymentEvent> events = rawStream
            .map(PaymentEvent::fromJson)
            .filter(Objects::nonNull);

        // Anomaly detection pipeline
        DataStream<Anomaly> anomalies = events
            .keyBy(PaymentEvent::getCardId)
            .process(new AnomalyDetection());

        // Serialize anomalies to JSON and send to Kafka topic psd_anomalies
        FlinkKafkaProducer<String> anomalySink = new FlinkKafkaProducer<>(
            "psd_anomalies",
            new SimpleStringSchema(),
            kafkaProperties
        );

        anomalies
            .map(Anomaly::toJson)
            .addSink(anomalySink);

        // Execute Flink job
        env.execute("PSD Anomaly Detector");
    }
}
