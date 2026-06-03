# PSD Visualizer (Streamlit)

Jasny interfejs z nawigacją w lewym panelu: **Alarmy** i **Statystyki**.

## Alarmy
- wyszukiwanie i filtry (cardId, userId, typ reguły, score)
- lista + wybór alarmu, karta szczegółów, mapa punktu
- mapa wszystkich przefiltrowanych alarmów
- wykres czasu i rozkład typów reguł

## Statystyki
- TP / FP / FN / TN, precision, recall, F1, accuracy
- wykres kołowy, heatmapa, wskaźnik accuracy
- tabela i wykresy per reguła (HIGH_AMOUNT, …)

## Uruchomienie
```bash
pip install -r requirements.txt
streamlit run app.py
```

Docker: `docker compose build psd_visualizer_app && docker compose up -d psd_visualizer_app`
