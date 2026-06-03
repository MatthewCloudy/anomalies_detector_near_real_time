import os
from dotenv import load_dotenv

load_dotenv()

MONGO_URI = os.getenv('MONGO_URI', 'mongodb://mongodb:password@psd_mongodb:27017')
MONGO_DB = os.getenv('MONGO_DB', 'psd_visualizer')
MONGO_COLLECTION_VISUALIZER = os.getenv('MONGO_COLLECTION_VISUALIZER', 'visualizer_records')
MONGO_COLLECTION_ALARMS = os.getenv('MONGO_COLLECTION_ALARMS', 'alarm_records')
