# PSD Visualizer Kafka Consumer

Konsument Kafka zapisujący dane do MongoDB dla aplikacji Streamlit.

## Topiki
- `psd_visualizer` — płatności z symulatora (`utcMsEpoch`, `isFraud`, `groundTruth`, …)
- `psd_anomalies` — alarmy z detektora Flink (`eventUtcMs`, `types`, `reason`, `score`, …)

## Co robi konsument
- zapisuje płatności do `visualizer_records`
- zapisuje alarmy do `alarm_records`
- po alarmie aktualizuje pasującą płatność (`cardId` + `utcMsEpoch` = `eventUtcMs`): `detected`, `anomalyTypes`, `alarmReason`, `alarmScore`
- gdy płatność przyjdzie po alarmie, próbuje dopiąć wcześniejszy alarm z kolekcji

## Konfiguracja
- `KAFKA_BOOTSTRAP`, `VISUALIZER_TOPIC`, `ALARM_TOPIC`
- `MONGO_URI`, `MONGO_DB`, `MONGO_COLLECTION_VISUALIZER`, `MONGO_COLLECTION_ALARMS`

## Uruchomienie
```bash
pip install -r requirements.txt
python consumer.py
```
