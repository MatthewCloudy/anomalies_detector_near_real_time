"""Ładowanie i łączenie danych z MongoDB (płatności + alarmy Flinka)."""

from __future__ import annotations

import pandas as pd
from pymongo import MongoClient

from config import (
    MONGO_COLLECTION_ALARMS,
    MONGO_COLLECTION_VISUALIZER,
    MONGO_DB,
    MONGO_URI,
)

PAYMENT_TIME_COLUMN = 'utcMsEpoch'
ALARM_TIME_COLUMN = 'eventUtcMs'

PAYMENT_DISPLAY_COLUMNS = [
    'cardId',
    'userId',
    PAYMENT_TIME_COLUMN,
    'amountGr',
    'latitude',
    'longitude',
    'isFraud',
    'groundTruth',
    'detected',
    'anomalyTypes',
    'alarmReason',
    'alarmScore',
]

ALARM_DISPLAY_COLUMNS = [
    'cardId',
    'userId',
    ALARM_TIME_COLUMN,
    'detectedAtUtcMs',
    'types',
    'reason',
    'score',
    'amountGr',
    'latitude',
    'longitude',
]


def get_client() -> MongoClient:
    return MongoClient(MONGO_URI)


def load_collection(collection_name: str) -> pd.DataFrame:
    client = get_client()
    db = client[MONGO_DB]
    records = list(db[collection_name].find())
    if not records:
        return pd.DataFrame()
    df = pd.DataFrame(records)
    if '_id' in df.columns:
        df = df.drop(columns=['_id'])
    return df


def load_payments() -> pd.DataFrame:
    return load_collection(MONGO_COLLECTION_VISUALIZER)


def load_alarms() -> pd.DataFrame:
    return load_collection(MONGO_COLLECTION_ALARMS)


def normalize_types(value) -> list[str]:
    if value is None or (isinstance(value, float) and pd.isna(value)):
        return []
    if isinstance(value, list):
        return [str(item) for item in value if item is not None]
    return [str(value)]


def types_match_filter(value, selected: list[str]) -> bool:
    if not selected:
        return True
    types = normalize_types(value)
    return any(item in selected for item in types)


def ground_truth(row: pd.Series) -> bool | None:
    if 'isFraud' in row.index and pd.notna(row['isFraud']):
        return bool(row['isFraud'])
    if 'groundTruth' in row.index and pd.notna(row['groundTruth']):
        return bool(row['groundTruth'])
    if 'isOk' in row.index and pd.notna(row['isOk']):
        return not bool(row['isOk'])
    return None


def normalize_join_keys(df: pd.DataFrame, time_column: str) -> pd.DataFrame:
    if df.empty:
        return df
    normalized = df.copy()
    if 'cardId' in normalized.columns:
        normalized['cardId'] = pd.to_numeric(normalized['cardId'], errors='coerce')
    if time_column in normalized.columns:
        normalized[time_column] = pd.to_numeric(normalized[time_column], errors='coerce')
    return normalized.dropna(subset=['cardId', time_column])


def merge_type_lists(existing, joined) -> list[str]:
    return list(dict.fromkeys(normalize_types(existing) + normalize_types(joined)))


def join_keys(df: pd.DataFrame, time_column: str) -> set[tuple[int, int]]:
    normalized = normalize_join_keys(df, time_column)
    if normalized.empty:
        return set()
    return {
        (int(row.cardId), int(getattr(row, time_column)))
        for row in normalized.itertuples()
    }


def build_alarms_index(alarms: pd.DataFrame) -> pd.DataFrame:
    if alarms.empty or ALARM_TIME_COLUMN not in alarms.columns:
        return pd.DataFrame(columns=['cardId', PAYMENT_TIME_COLUMN, 'anomalyTypes', 'alarmReason', 'alarmScore'])

    indexed = normalize_join_keys(alarms, ALARM_TIME_COLUMN)
    indexed['anomalyTypes'] = indexed['types'].apply(normalize_types) if 'types' in indexed.columns else [[]] * len(indexed)

    agg: dict = {
        'anomalyTypes': ('anomalyTypes', lambda values: list(dict.fromkeys(t for lst in values for t in lst))),
    }
    if 'reason' in indexed.columns:
        agg['alarmReason'] = ('reason', 'first')
    if 'score' in indexed.columns:
        agg['alarmScore'] = ('score', 'max')

    grouped = indexed.groupby(['cardId', ALARM_TIME_COLUMN], as_index=False).agg(**agg)
    return grouped.rename(columns={ALARM_TIME_COLUMN: PAYMENT_TIME_COLUMN})


def enrich_payments_with_alarms(payments: pd.DataFrame, alarms: pd.DataFrame) -> pd.DataFrame:
    if payments.empty:
        return payments

    enriched = normalize_join_keys(payments, PAYMENT_TIME_COLUMN)
    if PAYMENT_TIME_COLUMN not in enriched.columns:
        enriched[PAYMENT_TIME_COLUMN] = pd.NA

    alarm_index = build_alarms_index(alarms)
    if alarm_index.empty:
        if 'detected' not in enriched.columns:
            enriched['detected'] = False
        if 'anomalyTypes' not in enriched.columns:
            enriched['anomalyTypes'] = None
        enriched['detected'] = enriched['detected'].fillna(False).astype(bool)
        return enriched

    alarm_index = alarm_index.rename(columns={
        'anomalyTypes': '_join_anomalyTypes',
        'alarmReason': '_join_alarmReason',
        'alarmScore': '_join_alarmScore',
    })

    merged = enriched.merge(alarm_index, on=['cardId', PAYMENT_TIME_COLUMN], how='left')

    if '_join_anomalyTypes' in merged.columns:
        if 'anomalyTypes' in merged.columns:
            merged['anomalyTypes'] = merged.apply(
                lambda row: merge_type_lists(row.get('anomalyTypes'), row.get('_join_anomalyTypes')),
                axis=1,
            )
        else:
            merged['anomalyTypes'] = merged['_join_anomalyTypes'].apply(normalize_types)
        merged = merged.drop(columns=['_join_anomalyTypes'])

    for target, join_col in (('alarmReason', '_join_alarmReason'), ('alarmScore', '_join_alarmScore')):
        if join_col not in merged.columns:
            continue
        if target in merged.columns:
            merged[target] = merged[target].combine_first(merged[join_col])
        else:
            merged[target] = merged[join_col]
        merged = merged.drop(columns=[join_col])

    joined_detected = merged['anomalyTypes'].apply(lambda value: len(normalize_types(value)) > 0)
    if 'detected' in merged.columns:
        merged['detected'] = merged['detected'].fillna(False).astype(bool) | joined_detected
    else:
        merged['detected'] = joined_detected

    return merged


def pick_columns(df: pd.DataFrame, preferred: list[str]) -> list[str]:
    return [column for column in preferred if column in df.columns]


def count_unmatched_alarms(payments: pd.DataFrame, alarms: pd.DataFrame) -> int:
    if alarms.empty or ALARM_TIME_COLUMN not in alarms.columns:
        return 0
    if payments.empty or PAYMENT_TIME_COLUMN not in payments.columns:
        return len(alarms)

    payment_keys = join_keys(payments, PAYMENT_TIME_COLUMN)
    alarm_keys = join_keys(alarms, ALARM_TIME_COLUMN)
    return len(alarm_keys - payment_keys)


def classification_metrics(enriched_payments: pd.DataFrame) -> dict | None:
    if enriched_payments.empty:
        return None

    labeled = enriched_payments.copy()
    labeled['truth'] = labeled.apply(ground_truth, axis=1)
    labeled = labeled[labeled['truth'].notna()]
    if labeled.empty:
        return None

    labeled['predicted'] = labeled['detected'].fillna(False).map(lambda detected: 'alarm' if detected else 'ok')

    tp = int(((labeled['predicted'] == 'alarm') & labeled['truth']).sum())
    fp = int(((labeled['predicted'] == 'alarm') & ~labeled['truth']).sum())
    fn = int(((labeled['predicted'] == 'ok') & labeled['truth']).sum())
    tn = int(((labeled['predicted'] == 'ok') & ~labeled['truth']).sum())

    precision = tp / (tp + fp) if tp + fp else 0.0
    recall = tp / (tp + fn) if tp + fn else 0.0
    f1 = (2 * precision * recall / (precision + recall)) if precision + recall else 0.0

    accuracy = (tp + tn) / len(labeled) if len(labeled) else 0.0

    return {
        'tp': tp,
        'fp': fp,
        'fn': fn,
        'tn': tn,
        'fraud_total': tp + fn,
        'precision': precision,
        'recall': recall,
        'f1': f1,
        'accuracy': accuracy,
        'labeled_events': len(labeled),
    }


def labeled_predictions(enriched_payments: pd.DataFrame) -> pd.DataFrame:
    if enriched_payments.empty:
        return pd.DataFrame()

    labeled = enriched_payments.copy()
    labeled['truth'] = labeled.apply(ground_truth, axis=1)
    labeled = labeled[labeled['truth'].notna()].copy()
    if labeled.empty:
        return labeled

    labeled['detected'] = labeled['detected'].fillna(False).astype(bool)
    labeled['outcome'] = labeled.apply(
        lambda row: 'TP'
        if row['detected'] and row['truth']
        else 'FP'
        if row['detected'] and not row['truth']
        else 'FN'
        if not row['detected'] and row['truth']
        else 'TN',
        axis=1,
    )
    return labeled


def per_rule_metrics(enriched_payments: pd.DataFrame, alarms: pd.DataFrame) -> pd.DataFrame:
    labeled = labeled_predictions(enriched_payments)
    rule_sources: set[str] = set()

    if not alarms.empty and 'types' in alarms.columns:
        for value in alarms['types']:
            rule_sources.update(normalize_types(value))
    if not labeled.empty and 'anomalyTypes' in labeled.columns:
        for value in labeled['anomalyTypes']:
            rule_sources.update(normalize_types(value))

    rows: list[dict] = []
    for rule in sorted(rule_sources):
        alarm_count = 0
        if not alarms.empty and 'types' in alarms.columns:
            alarm_count = int(alarms['types'].apply(lambda value: rule in normalize_types(value)).sum())

        if labeled.empty or 'anomalyTypes' not in labeled.columns:
            rows.append({'Reguła': rule, 'Alarmy': alarm_count, 'TP': 0, 'FP': 0, 'Precyzja': None})
            continue

        subset = labeled[labeled['anomalyTypes'].apply(lambda value: rule in normalize_types(value))]
        tp = int((subset['outcome'] == 'TP').sum()) if not subset.empty else 0
        fp = int((subset['outcome'] == 'FP').sum()) if not subset.empty else 0
        precision = tp / (tp + fp) if tp + fp else None
        rows.append({
            'rule': rule,
            'alarms': alarm_count,
            'matched_events': len(subset),
            'tp': tp,
            'fp': fp,
            'precision': precision,
        })

    return pd.DataFrame(rows)


def filter_alarms(
    alarms: pd.DataFrame,
    *,
    search: str = '',
    card_id: int | None = None,
    user_id: int | None = None,
    type_filter: list[str] | None = None,
    min_score: float | None = None,
    max_score: float | None = None,
) -> pd.DataFrame:
    if alarms.empty:
        return alarms

    view = alarms.copy()
    if card_id is not None:
        view = view[view['cardId'] == card_id]
    if user_id is not None and 'userId' in view.columns:
        view = view[view['userId'] == user_id]
    if type_filter and 'types' in view.columns:
        view = view[view['types'].apply(lambda value: types_match_filter(value, type_filter))]
    if min_score is not None and 'score' in view.columns:
        view = view[view['score'] >= min_score]
    if max_score is not None and 'score' in view.columns:
        view = view[view['score'] <= max_score]

    if search.strip():
        query = search.strip().lower()
        mask = pd.Series(False, index=view.index)
        for column in ('cardId', 'userId', 'reason', 'types', ALARM_TIME_COLUMN):
            if column not in view.columns:
                continue
            mask |= view[column].astype(str).str.lower().str.contains(query, na=False)
        view = view[mask]

    return view.reset_index(drop=True)


def format_epoch_ms(value) -> str:
    if value is None or (isinstance(value, float) and pd.isna(value)):
        return '—'
    try:
        return pd.to_datetime(int(value), unit='ms', utc=True).strftime('%Y-%m-%d %H:%M:%S UTC')
    except (TypeError, ValueError):
        return str(value)
