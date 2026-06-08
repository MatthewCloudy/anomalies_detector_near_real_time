import os
from dotenv import load_dotenv

load_dotenv()

KAFKA_BOOTSTRAP = os.getenv('KAFKA_BOOTSTRAP', 'localhost:9092')
VISUALIZER_TOPIC = os.getenv('VISUALIZER_TOPIC', 'psd_visualizer')
GENERATOR_TOPIC = os.getenv('GENERATOR_TOPIC', 'psd_generator')
MONGO_URI = os.getenv('MONGO_URI', 'mongodb://mongodb:password@localhost:27017')
MONGO_DB = os.getenv('MONGO_DB', 'psd')
MONGO_COLLECTION = os.getenv('MONGO_COLLECTION_VISUALIZER', 'users')
