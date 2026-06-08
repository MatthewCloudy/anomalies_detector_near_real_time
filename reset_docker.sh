#!/usr/bin/env bash
# Deletes everything related to the project from Docker. The content in databases is also removed!

docker compose down psd_mongodb psd_kafka psd_kafka_init psd_generator psd_jobmanager psd_taskmanager \
  psd_anomaly_detector psd_visualizer_consumer psd_visualizer_app psd_test_visualizer psd_kafdrop --rmi local
docker volume rm psd_mongodb_data
