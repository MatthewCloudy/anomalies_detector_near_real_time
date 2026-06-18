#!/bin/bash

FLINK_JOBMANAGER=${FLINK_JOBMANAGER:-psd_jobmanager}
FLINK_PORT=${FLINK_PORT:-8081}
FLINK_ADDRESS="${FLINK_JOBMANAGER}:${FLINK_PORT}"
JAR_PATH="/opt/flink/usrlib/anomaly_detector_hoeffding-1.0.jar"
MAIN_CLASS="main.App"
MAX_RETRIES=30
RETRY_DELAY=2
SUBMITTED_JOB_ID=""

echo "HOEFFDING_MODE=${HOEFFDING_MODE:-predict}"

cancel_flink_job() {
    local jid="$1"
    if [ -z "$jid" ]; then
        return
    fi
    echo "Cancelling Flink job ${jid}..."
    /opt/flink/bin/flink cancel -m "${FLINK_ADDRESS}" "${jid}" 2>/dev/null || true
}

cancel_all_running_jobs() {
    echo "Checking for running Flink jobs..."
    mapfile -t running_jobs < <(
        /opt/flink/bin/flink list -m "${FLINK_ADDRESS}" -r 2>/dev/null \
            | grep -oE '[a-f0-9]{32}' \
            | sort -u
    )

    if [ "${#running_jobs[@]}" -eq 0 ]; then
        echo "No running Flink jobs."
        return
    fi

    for jid in "${running_jobs[@]}"; do
        cancel_flink_job "${jid}"
    done
    sleep 2
}

on_shutdown() {
    cancel_flink_job "${SUBMITTED_JOB_ID}"
    exit 0
}

trap on_shutdown SIGTERM SIGINT

echo "Waiting for Flink JobManager at ${FLINK_ADDRESS}..."

for i in $(seq 1 $MAX_RETRIES); do
    if curl -s "http://${FLINK_ADDRESS}" > /dev/null; then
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

cancel_all_running_jobs

echo "Submitting Hoeffding job to Flink..."
submit_output=$(/opt/flink/bin/flink run -m "${FLINK_ADDRESS}" -c "${MAIN_CLASS}" "${JAR_PATH}" 2>&1)
submit_status=$?
echo "${submit_output}"

if [ $submit_status -ne 0 ]; then
    echo "Failed to submit Flink job"
    exit 1
fi

SUBMITTED_JOB_ID=$(echo "${submit_output}" | grep -oE 'JobID [a-f0-9]{32}' | awk '{print $2}')
echo "Job submitted successfully (JobID=${SUBMITTED_JOB_ID})"

tail -f /dev/null
