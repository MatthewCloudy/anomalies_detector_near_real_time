#!/bin/bash

FLINK_JOBMANAGER=${FLINK_JOBMANAGER:-psd_jobmanager}
FLINK_PORT=${FLINK_PORT:-8081}
JAR_PATH="/opt/flink/usrlib/anomaly_detector_window-1.0.jar"
MAIN_CLASS="main.App"
MAX_RETRIES=30
RETRY_DELAY=2

echo "Waiting for Flink JobManager at ${FLINK_JOBMANAGER}:${FLINK_PORT}..."

for i in $(seq 1 $MAX_RETRIES); do
    if curl -s "http://${FLINK_JOBMANAGER}:${FLINK_PORT}" > /dev/null; then
        echo "Flink JobManager is available!"
        break
    fi
    if [ $i -eq $MAX_RETRIES ]; then
        echo "Failed to connect to Flink JobManager after $MAX_RETRIES attempts"
        exit 1
    fi
    echo "Attempt $i/$MAX_RETRIES - Flink JobManager not ready, waiting ${RETRY_DELAY}s..."
    sleep $RETRY_DELAY
done

echo "Submitting window job to Flink..."
if ! /opt/flink/bin/flink run -m ${FLINK_JOBMANAGER}:8081 -c ${MAIN_CLASS} ${JAR_PATH}; then
    echo "Failed to submit Flink job"
    exit 1
fi

echo "Job submitted successfully"
tail -f /dev/null
