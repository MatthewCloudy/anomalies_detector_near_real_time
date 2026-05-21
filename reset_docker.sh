#!/usr/bin/env bash
# Deletes everything related to the project from Docker. The content in databases is also removed!

docker compose down psd_mongodb psd_kafka psd_generator --rmi local
docker volume rm psd_mongodb_data

# docker exec -it psd_mongodb mongosh -u mongodb -p password
# use payments_db
# db.payments.find().pretty()

# docker exec -it psd_kafka bash
# /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic psd_visualizer --from-beginning
