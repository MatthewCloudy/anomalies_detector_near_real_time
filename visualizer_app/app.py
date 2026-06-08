import streamlit as st
import pandas as pd
import folium
from streamlit_folium import st_folium

from charts import (
    accuracy_gauge,
    alarms_by_type_chart,
    alarms_timeline,
    confusion_heatmap,
    confusion_pie,
    rule_precision_chart,
    rule_volume_chart,
)
from data import (
    ALARM_DISPLAY_COLUMNS,
    classification_metrics,
    count_unmatched_alarms,
    enrich_payments_with_alarms,
    filter_alarms,
    format_epoch_ms,
    load_alarms,
    load_payments,
    normalize_types,
    per_rule_metrics,
    pick_columns,
)
from ui import (
    apply_theme,
    page_header,
    render_detail_grid,
    render_refresh_controls,
    render_tags,
    sidebar_nav,
)


@st.cache_data(ttl=5, show_spinner=False)
def load_data():
    return load_payments(), load_alarms()


def render_map(df: pd.DataFrame, *, zoom: int = 6, height: int = 360) -> None:
    st.markdown('<div class="map-shell">', unsafe_allow_html=True)
    if df.empty or 'latitude' not in df.columns or 'longitude' not in df.columns:
        st.info('Brak danych lokalizacyjnych.')
        st.markdown('</div>', unsafe_allow_html=True)
        return

    valid = df[df['latitude'].notna() & df['longitude'].notna()]
    if valid.empty:
        st.info('Brak poprawnych współrzędnych.')
        st.markdown('</div>', unsafe_allow_html=True)
        return

    center = (valid['latitude'].mean(), valid['longitude'].mean())
    map_ = folium.Map(location=center, zoom_start=zoom, tiles='CartoDB positron', control_scale=True)
    for _, row in valid.iterrows():
        types = normalize_types(row.get('types'))
        popup = (
            f"<b>cardId:</b> {row.get('cardId')}<br>"
            f"<b>userId:</b> {row.get('userId')}<br>"
            f"<b>typ:</b> {', '.join(types) or '—'}<br>"
            f"<b>score:</b> {row.get('score', '—')}"
        )
        folium.CircleMarker(
            location=(row['latitude'], row['longitude']),
            radius=8 if len(valid) == 1 else 5,
            popup=folium.Popup(popup, max_width=240),
            color='#dc2626',
            fill=True,
            fill_color='#f87171',
            fill_opacity=0.9,
            weight=2,
        ).add_to(map_)
    st_folium(map_, width=None, height=height, returned_objects=[])
    st.markdown('</div>', unsafe_allow_html=True)


def render_alarm_detail(record: dict) -> None:
    types = normalize_types(record.get('types'))
    score = record.get('score', '—')
    if isinstance(score, float):
        score = f'{score:.2f}'

    grid = render_detail_grid([
        ('Karta', record.get('cardId', '—'), False),
        ('Użytkownik', record.get('userId', '—'), False),
        ('Czas zdarzenia', format_epoch_ms(record.get('eventUtcMs')), False),
        ('Wykryto', format_epoch_ms(record.get('detectedAtUtcMs')), False),
        ('Ocena ryzyka', score, False),
        ('Kwota', f"{record.get('amountGr', 0) / 100:.2f} zł" if record.get('amountGr') is not None else "—", False),
        ('Typy anomalii', ', '.join(types) or '—', True),
        ('Powód', record.get('reason', '—'), True),
    ])
    st.markdown(
        f"""
        <div class="section-card">
            <p class="section-title">Szczegóły alarmu</p>
            {grid}
            <div style="margin-top:0.75rem">{render_tags(types)}</div>
        </div>
        """,
        unsafe_allow_html=True,
    )


def select_alarm_index(filtered: pd.DataFrame, key: str) -> int:
    if filtered.empty:
        return 0

    table_cols = pick_columns(filtered, ALARM_DISPLAY_COLUMNS)
    display = filtered[table_cols].copy()
    if 'eventUtcMs' in display.columns:
        display['eventUtcMs'] = display['eventUtcMs'].apply(format_epoch_ms)

    try:
        selection = st.dataframe(
            display,
            use_container_width=True,
            hide_index=True,
            height=min(420, 48 + len(display) * 38),
            on_select='rerun',
            selection_mode='single-row',
            key=key,
        )
        if selection.selection.rows:
            return int(selection.selection.rows[0])
    except TypeError:
        options = [
            f"#{pos} | card {row.get('cardId')} | {format_epoch_ms(row.get('eventUtcMs'))}"
            for pos, (_, row) in enumerate(filtered.iterrows())
        ]
        return st.selectbox('Wybierz alarm', range(len(options)), format_func=lambda i: options[i], index=0)

    return 0


def page_alarms(alarms: pd.DataFrame) -> None:
    page_header('Alarmy', 'Przegląd alertów z detektora Flink — filtruj, wybierz wiersz, zobacz mapę.')

    if alarms.empty:
        st.info('Brak alarmów w bazie. Uruchom symulator i pipeline Flinka.')
        return

    with st.container(border=True):
        st.markdown('**Filtry**')
        c1, c2, c3, c4 = st.columns([2, 1, 1, 1.2])
        search = c1.text_input('Szukaj', placeholder='cardId, userId, reason, typ…')
        card_id_raw = c2.text_input('cardId', placeholder='cardId')
        user_id_raw = c3.text_input('userId', placeholder='userId')

        card_id = int(card_id_raw) if card_id_raw.strip().isdigit() else None
        user_id = int(user_id_raw) if user_id_raw.strip().isdigit() else None

        type_options = sorted({t for value in alarms['types'] for t in normalize_types(value)}) if 'types' in alarms.columns else []
        type_filter = c4.multiselect('Typ reguły', type_options, placeholder='Wszystkie')

        min_score, max_score = None, None
        if 'score' in alarms.columns:
            min_score, max_score = st.slider(
                'Zakres ocen ryzyka',
                float(alarms['score'].min()),
                float(alarms['score'].max()),
                (float(alarms['score'].min()), float(alarms['score'].max())),
            )

    filtered = filter_alarms(
        alarms,
        search=search,
        card_id=card_id,
        user_id=user_id,
        type_filter=type_filter or None,
        min_score=min_score,
        max_score=max_score,
    )

    st.markdown('<div class="kpi-row">', unsafe_allow_html=True)
    k1, k2, k3 = st.columns(3)
    k1.metric('Wszystkie', len(alarms))
    k2.metric('Po filtrach', len(filtered))
    k3.metric('Unikalne karty', filtered['cardId'].nunique() if not filtered.empty else 0)
    st.markdown('</div>', unsafe_allow_html=True)

    if filtered.empty:
        st.warning('Brak alarmów dla podanych filtrów.')
        return

    tab_list, tab_charts = st.tabs(['Lista i szczegóły', 'Wykresy'])

    with tab_list:
        left, right = st.columns([1.15, 1], gap='large')
        with left:
            with st.container(border=True):
                st.markdown('**Lista alarmów**')
                selected_pos = select_alarm_index(filtered, key='alarms_table')
            record = filtered.iloc[selected_pos].to_dict()

        with right:
            render_alarm_detail(record)
            render_map(pd.DataFrame([record]), zoom=8, height=340)

        with st.container(border=True):
            st.markdown('**Mapa wszystkich przefiltrowanych alarmów**')
            render_map(filtered, zoom=5, height=400)

    with tab_charts:
        c_left, c_right = st.columns(2)
        timeline = alarms_timeline(filtered)
        type_chart = alarms_by_type_chart(filtered)
        if timeline is not None:
            c_left.plotly_chart(timeline, use_container_width=True)
        if type_chart is not None:
            c_right.plotly_chart(type_chart, use_container_width=True)


def page_statistics(payments: pd.DataFrame, alarms: pd.DataFrame) -> None:
    page_header(
        'Statystyki detekcji',
        'Ocena analizatora: ground truth z symulatora a wykrycia z alarmów Flinka.',
    )

    if payments.empty:
        st.info('Brak płatności — uruchom symulator (`psd_visualizer`).')
        return

    enriched = enrich_payments_with_alarms(payments, alarms)
    metrics = classification_metrics(enriched)
    if metrics is None:
        st.warning('Brak etykiet ground truth — nie można policzyć TP/FP/FN/TN.')
        return

    st.markdown('<div class="kpi-row">', unsafe_allow_html=True)
    r1 = st.columns(6)
    r1[0].metric('Oszustwa z symulatora', metrics['fraud_total'])
    r1[1].metric('Trafienia (TP)', metrics['tp'])
    r1[2].metric('Fałszywe alarmy (FP)', metrics['fp'])
    r1[3].metric('Nietrafienia (FN)', metrics['fn'])
    r1[4].metric('Poprawne odrzucenia (TN)', metrics['tn'])
    r1[5].metric('Wciąż przetwarzane', count_unmatched_alarms(payments, alarms))
    st.markdown('</div>', unsafe_allow_html=True)

    r2 = st.columns(4)
    r2[0].metric('Precyzja (Precision)', f"{metrics['precision']:.1%}")
    r2[1].metric('Czułość (Recall)', f"{metrics['recall']:.1%}")
    r2[2].metric('F1', f"{metrics['f1']:.3f}")
    r2[3].metric('Dokładność (Accuracy)', f"{metrics['accuracy']:.1%}")

    st.caption(f"Zdarzenia z etykietą: {metrics['labeled_events']}")

    tab_overview, tab_rules = st.tabs(['Macierz pomyłek', 'Reguły'])

    with tab_overview:
        left, right = st.columns([1, 1])
        left.plotly_chart(confusion_pie(metrics), use_container_width=True)
        right.plotly_chart(accuracy_gauge(metrics['accuracy']), use_container_width=True)
        st.plotly_chart(confusion_heatmap(metrics), use_container_width=True)

    with tab_rules:
        rule_df = per_rule_metrics(enriched, alarms)
        if rule_df.empty:
            st.info('Brak danych o typach reguł.')
            return

        display_rules = rule_df.copy()
        if 'precision' in display_rules.columns:
            display_rules['precision'] = display_rules['precision'].apply(
                lambda value: f'{value:.1%}' if value is not None and pd.notna(value) else '—'
            )
        st.dataframe(display_rules, use_container_width=True, hide_index=True)

        c1, c2 = st.columns(2)
        precision_chart = rule_precision_chart(rule_df)
        volume_chart = rule_volume_chart(rule_df)
        if precision_chart is not None:
            c1.plotly_chart(precision_chart, use_container_width=True)
        else:
            c1.info('Brak danych do precyzji dla reguły.')
        if volume_chart is not None:
            c2.plotly_chart(volume_chart, use_container_width=True)


def main() -> None:
    st.set_page_config(
        page_title='Wizualizator alarmów',
        page_icon='🛡️',
        layout='wide',
        initial_sidebar_state='expanded',
    )
    apply_theme()

    refresh_count = render_refresh_controls()
    if refresh_count > 0:
        load_data.clear()

    page = sidebar_nav()

    if st.sidebar.button('Odśwież teraz', use_container_width=True, type='primary'):
        load_data.clear()
        st.rerun()

    payments, alarms = load_data()
    st.sidebar.metric('Płatności w bazie', len(payments))
    st.sidebar.metric('Alarmy w bazie', len(alarms))

    if page == 'Alarmy':
        page_alarms(alarms)
    else:
        page_statistics(payments, alarms)


if __name__ == '__main__':
    main()
