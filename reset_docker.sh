#!/usr/bin/env bash
# Deletes everything related to the project from Docker. The content in databases is also removed!

docker compose down psd_mongodb psd_kafka psd_generator --rmi local
docker volume rm psd_mongodb_data
