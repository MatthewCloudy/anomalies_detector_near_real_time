import random
from math import radians, sin, cos, sqrt, atan2, log10
from pymongo import MongoClient, DESCENDING
from config import MONGO_DB, MONGO_URI, MONGO_COLLECTION_USERS, MONGO_DB_VISUALIZER, MONGO_COLLECTION_PAYMENTS


class User:
    def __init__(self, record):
        self.user_id = int(record["userId"])
        self.card_ids = [int(card["cardId"]) for card in record.get("cards", [])]

        home = record.get("scheduler", {}).get("home", {})
        self.home_latitude = float(home["latitude"])
        self.home_longitude = float(home["longitude"])

        self.markers = ["circle", "square", "diamond", "cross", "x", "triangle-up", "star", "star-triangle-up"]

    def _haversine_km(self, lat, lon):
        r = 6371.0
        dlat = radians(lat - self.home_latitude)
        dlon = radians(lon - self.home_longitude)
        a = (sin(dlat / 2) ** 2 + cos(radians(self.home_latitude)) * cos(radians(lat)) * sin(dlon / 2) ** 2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))

    def build_payment(self, payment):
        amount_pln = int(payment["amountGr"]) / 100

        distance = self._haversine_km(float(payment["latitude"]), float(payment["longitude"]))

        hour = (float(payment["localMsEpoch"]) / 3600000.0) % 24.0

        try:
            marker_idx = self.card_ids.index(int(payment["cardId"]))
        except ValueError:
            marker_idx = 0

        point = {
            "x": hour,
            "y": distance,
            "marker": {
                "symbol": self.markers[marker_idx % len(self.markers)],
                "size": 5 * (log10(max(amount_pln, 0.02))),
                "color": "blue",
            },
            "customdata": {**payment, "amountPln": amount_pln},
        }

        return point

    def random_card_id(self):
        return random.choice(self.card_ids)


class UserManager:
    def __init__(self):
        self.client = MongoClient(MONGO_URI)
        self.db = self.client[MONGO_DB]
        self.db_visualizer = self.client[MONGO_DB_VISUALIZER]
        self.users = self.load_users()

    def load_users(self):
        result = {}
        for record in self.db[MONGO_COLLECTION_USERS].find():
            user = User(record)
            result[str(user.user_id)] = user
        return result

    def get_payments(self, user_id):
        records = (
            self.db_visualizer[MONGO_COLLECTION_PAYMENTS]
            .find({"userId": int(user_id)}, {"_id": 0})
            .sort("utcMsEpoch", DESCENDING)
            .limit(100)
        )

        records_list = list(records)
        if not records_list:
            return []

        user = self.users[str(user_id)]
        return [user.build_payment(payment) for payment in records_list]

    def random_fraud(self, frauds):
        user = random.choice(list(self.users.values()))
        return {
            "type": random.choice(frauds),
            "userId": user.user_id,
            "cardId": user.random_card_id(),
        }
