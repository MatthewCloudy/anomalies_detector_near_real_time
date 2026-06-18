# PSD 2026L

# Plik .env

```
MONGO_INITDB_ROOT_USERNAME=mongodb
MONGO_INITDB_ROOT_PASSWORD=password
```

# Uruchomienie

`docker compose up` — system z domyślnym detektorem **regułowym** (`anomaly_detector`).

Inne moduły detektora (osobne profile / serwisy):

- **Hoeffding:** `docker compose --profile hoeffding up -d --build psd_anomaly_detector_hoeffding`
- **Okno czasowe:** `docker compose --profile window up -d --build psd_anomaly_detector_window`

Uruchamiaj **tylko jeden** detektor naraz (wspólny task slot Flinka).

`./reset_docker.sh` - do całkowitego wyczyszczenia kontenerów razem z bazą danych.

# Dostęp do systemu

Wizualizator alarmów: http://localhost:8501/

Testowy wizualizator danych ze sterowaniem generatorem: http://localhost:8502/

Flink UI: http://localhost:8081/

Kafdrop: http://localhost:9000/
