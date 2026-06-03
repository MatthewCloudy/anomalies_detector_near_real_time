import json
import logging

from kafka import KafkaConsumer
from pymongo import MongoClient

from config import (
    ALARM_TOPIC,
    KAFKA_BOOTSTRAP,
    MONGO_COLLECTION_ALARMS,
    MONGO_COLLECTION_VISUALIZER,
    MONGO_DB,
    MONGO_URI,
    VISUALIZER_TOPIC,
)

logging.basicConfig(level=logging.INFO, format='%(asctime)s %(levelname)s %(message)s')
LOGGER = logging.getLogger('visualizer_consumer')

PAYMENT_TIME_FIELD = 'utcMsEpoch'
ALARM_TIME_FIELD = 'eventUtcMs'


def build_mongo_client() -> MongoClient:
    return MongoClient(MONGO_URI)


def normalize_types(value) -> list:
    if value is None:
        return []
    if isinstance(value, list):
        return [str(item) for item in value if item is not None]
    return [str(value)]


def normalize_visualizer_record(record: dict) -> dict:
    has_label = any(key in record for key in ('isFraud', 'isOk', 'groundTruth', 'label'))
    if not has_label:
        record['groundTruth'] = None
        record['isFraud'] = None
        record['labelAvailable'] = False
    else:
        record['labelAvailable'] = True

    record.setdefault('detected', False)
    record.setdefault('anomalyTypes', [])
    record['sourceTopic'] = VISUALIZER_TOPIC
    return record


def normalize_alarm_record(record: dict) -> dict:
    record['sourceTopic'] = ALARM_TOPIC
    record['anomalyTypes'] = normalize_types(record.get('types'))
    return record


def link_alarm_to_payment(visualizer_collection, alarm: dict) -> None:
    card_id = alarm.get('cardId')
    event_ms = alarm.get(ALARM_TIME_FIELD)
    if card_id is None or event_ms is None:
        LOGGER.warning('Alarm without cardId/eventUtcMs, skip linking: %s', alarm)
        return

    update = {
        '$set': {
            'detected': True,
            'anomalyTypes': alarm.get('anomalyTypes', []),
            'alarmReason': alarm.get('reason'),
            'alarmScore': alarm.get('score'),
            'linkedAlarm': True,
        }
    }
    result = visualizer_collection.update_one(
        {PAYMENT_TIME_FIELD: event_ms, 'cardId': card_id},
        update,
    )
    if result.matched_count == 0:
        LOGGER.info(
            'No payment matched for alarm cardId=%s eventUtcMs=%s (payment may arrive later)',
            card_id,
            event_ms,
        )
    else:
        LOGGER.info('Linked alarm to payment cardId=%s eventUtcMs=%s', card_id, event_ms)


def consume() -> None:
    consumer = KafkaConsumer(
        VISUALIZER_TOPIC,
        ALARM_TOPIC,
        bootstrap_servers=KAFKA_BOOTSTRAP,
        value_deserializer=lambda value: json.loads(value.decode('utf-8')),
        auto_offset_reset='earliest',
        enable_auto_commit=True,
        consumer_timeout_ms=1000,
    )

    client = build_mongo_client()
    db = client[MONGO_DB]
    visualizer_collection = db[MONGO_COLLECTION_VISUALIZER]
    alarm_collection = db[MONGO_COLLECTION_ALARMS]

    LOGGER.info('Listening to topics: %s, %s', VISUALIZER_TOPIC, ALARM_TOPIC)

    while True:
        for message in consumer:
            topic = message.topic
            record = message.value

            if not isinstance(record, dict):
                LOGGER.warning('Skipping non-dict message from %s: %s', topic, record)
                continue

            if topic == VISUALIZER_TOPIC:
                record = normalize_visualizer_record(record)
                record.pop('_id', None)
                visualizer_collection.insert_one(record)
                LOGGER.info('Saved payment record cardId=%s utcMsEpoch=%s', record.get('cardId'), record.get(PAYMENT_TIME_FIELD))

                if record.get('detected'):
                    continue

                pending_alarm = alarm_collection.find_one(
                    {ALARM_TIME_FIELD: record.get(PAYMENT_TIME_FIELD), 'cardId': record.get('cardId')},
                    sort=[('_id', -1)],
                )
                if pending_alarm:
                    link_alarm_to_payment(visualizer_collection, pending_alarm)
            elif topic == ALARM_TOPIC:
                record = normalize_alarm_record(record)
                record.pop('_id', None)
                alarm_collection.insert_one(record)
                LOGGER.info('Saved alarm record cardId=%s eventUtcMs=%s', record.get('cardId'), record.get(ALARM_TIME_FIELD))
                link_alarm_to_payment(visualizer_collection, record)
            else:
                LOGGER.warning('Received message from unexpected topic: %s', topic)


if __name__ == '__main__':
    consume()
