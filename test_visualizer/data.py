from collections import deque
from math import radians, sin, cos, sqrt, atan2, log10
from pymongo import MongoClient
from config import MONGO_DB, MONGO_URI


MARKERS = ["circle", "square", "diamond", "cross", "x", "triangle-up", "star", "star-triangle-up"]

def haversine_km(lat1, lon1, lat2, lon2):
    r = 6371.0
    dlat = radians(lat2 - lat1)
    dlon = radians(lon2 - lon1)
    a = (sin(dlat / 2) ** 2 + cos(radians(lat1)) * cos(radians(lat2)) * sin(dlon / 2) ** 2)
    return 2 * r * atan2(sqrt(a), sqrt(1 - a))


class User:
    def __init__(self, record):
        self.user_id = int(record["userId"])
        self.card_ids = [int(card["cardId"]) for card in record.get("cards", [])]

        home = record.get("scheduler", {}).get("home", {})
        self.home_latitude = float(home["latitude"])
        self.home_longitude = float(home["longitude"])

        self.payments = deque(maxlen=100)

    def insert_payment(self, payment):
        amount_pln = int(payment["amountGr"]) / 100

        distance = haversine_km(self.home_latitude, self.home_longitude, float(payment["latitude"]), float(payment["longitude"]))

        hour = (int(payment["localMsEpoch"]) // 3600000.0) % 24.0

        try:
            marker_idx = self.card_ids.index(int(payment["cardId"]))
        except ValueError:
            marker_idx = 0

        point = {
            "x": hour,
            "y": max(amount_pln, 0.01),
            "marker": {
                "color": distance,
                "symbol": MARKERS[marker_idx % len(MARKERS)],
                "colorscale": [[0, "blue"], [0.2, "cyan"], [0.5, "yellow"], [1.0, "red"]],
                "cmin": 0,
                "cmax": 200,
                "colorbar": {"title": "Odległość"},
            },
            "customdata": payment,
        }

        self.payments.append(point)

    def get_payments(self):
        return list(self.payments)


def load_users():
    client = MongoClient(MONGO_URI)
    db = client[MONGO_DB]

    result = {}

    for record in db["users"].find():
        user = User(record)
        result[str(user.user_id)] = user

    return result
