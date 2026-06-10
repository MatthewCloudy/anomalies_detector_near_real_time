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


```
docker exec -it psd_mongodb mongosh -u mongodb -p password
use psd
db.payments.find().pretty()
db.payments.find({ cardId: Long("1") }).pretty()
```

```
docker exec -it psd_kafka bash
/opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic psd_visualizer --from-beginning
```

```
docker exec -it psd_kafka bash
/opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic psd_generator
{"type": "simulate", "fraudCommands": []}
{"type": "simulate", "fraudCommands": [{"type":"globalMassWithdraws","userId":1,"cardId":1}]}
{"type": "simulate", "fraudCommands": [{"type":"globalMassWithdraws","userId":1,"cardId":1},{"type":"localMassWithdraws","userId":2,"cardId":5}]}
{"type": "shutdown"}
```