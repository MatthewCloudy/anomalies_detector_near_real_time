# PSD 2026L

# Plik .env

```
MONGO_INITDB_ROOT_USERNAME=mongodb
MONGO_INITDB_ROOT_PASSWORD=password
```

# Uruchomienie

`docker compose up` - do zainstalowania i/lub uruchomienia systemu.

`./reset_docker.sh` - do całkowitego wyczyszczenia kontenerów razem z bazą danych.

# Dostęp do systemu

Wizualizator alarmów: http://localhost:8501/

Testowy wizualizator danych ze sterowaniem generatorem: http://localhost:8502/

Flink UI: http://localhost:8081/

Kafdrop: http://localhost:9000/
