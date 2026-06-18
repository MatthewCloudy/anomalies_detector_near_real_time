package main;

import main.flink.window.WindowedAnomalyDetection;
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
        StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();
        env.setParallelism(1);

        Properties kafkaProperties = new Properties();
        kafkaProperties.setProperty("bootstrap.servers", "psd_kafka:9092");
        kafkaProperties.setProperty("group.id", "psd_anomaly_detector_window");

        FlinkKafkaConsumer<String> kafkaSource =
            new FlinkKafkaConsumer<>("psd_analyzer", new SimpleStringSchema(), kafkaProperties);
        kafkaSource.setStartFromLatest();

        DataStream<String> rawStream = env.addSource(kafkaSource);

        DataStream<PaymentEvent> events = rawStream
            .map(PaymentEvent::fromJson)
            .filter(Objects::nonNull);

        DataStream<Anomaly> anomalies = WindowedAnomalyDetection.apply(events);

        FlinkKafkaProducer<String> anomalySink = new FlinkKafkaProducer<>(
            "psd_anomalies",
            new SimpleStringSchema(),
            kafkaProperties
        );

        anomalies
            .map(Anomaly::toJson)
            .addSink(anomalySink);

        env.execute("PSD Anomaly Detector (Window)");
    }
}
