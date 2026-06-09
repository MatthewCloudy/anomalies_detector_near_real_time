import os
from dotenv import load_dotenv

load_dotenv()

KAFKA_BOOTSTRAP = os.getenv('KAFKA_BOOTSTRAP', 'localhost:9092')
GENERATOR_TOPIC = os.getenv('GENERATOR_TOPIC', 'psd_generator')
MONGO_URI = os.getenv('MONGO_URI', 'mongodb://mongodb:password@localhost:27017')
MONGO_DB = os.getenv('MONGO_DB', 'psd')
MONGO_DB_VISUALIZER = os.getenv('MONGO_DB_VISUALIZER', 'psd_visualizer')
MONGO_COLLECTION_USERS = os.getenv('MONGO_COLLECTION_USERS', 'users')
MONGO_COLLECTION_PAYMENTS = os.getenv('MONGO_COLLECTION_PAYMENTS', 'visualizer_records')
