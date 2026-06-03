import os
from dotenv import load_dotenv

load_dotenv()

KAFKA_BOOTSTRAP = os.getenv('KAFKA_BOOTSTRAP', 'psd_kafka:9092')
VISUALIZER_TOPIC = os.getenv('VISUALIZER_TOPIC', 'psd_visualizer')
ALARM_TOPIC = os.getenv('ALARM_TOPIC', 'psd_anomalies')
MONGO_URI = os.getenv('MONGO_URI', 'mongodb://mongodb:password@psd_mongodb:27017')
MONGO_DB = os.getenv('MONGO_DB', 'psd_visualizer')
MONGO_COLLECTION_VISUALIZER = os.getenv('MONGO_COLLECTION_VISUALIZER', 'visualizer_records')
MONGO_COLLECTION_ALARMS = os.getenv('MONGO_COLLECTION_ALARMS', 'alarm_records')
