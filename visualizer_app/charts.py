import pandas as pd
import plotly.express as px
import plotly.graph_objects as go

COLORS = {
    'tp': '#059669',
    'fp': '#dc2626',
    'fn': '#d97706',
    'tn': '#64748b',
    'primary': '#2563eb',
    'grid': '#e2e8f0',
    'text': '#0f172a',
    'muted': '#64748b',
}

PLOTLY_LAYOUT = dict(
    paper_bgcolor='rgba(255,255,255,0)',
    plot_bgcolor='rgba(255,255,255,0)',
    font=dict(family='DM Sans, sans-serif', color=COLORS['text'], size=13),
    margin=dict(l=16, r=16, t=44, b=16),
    title=dict(font=dict(size=15, color=COLORS['text'])),
)


def _apply_layout(fig: go.Figure, height: int | None = None) -> go.Figure:
    fig.update_layout(**PLOTLY_LAYOUT)
    fig.update_xaxes(showgrid=True, gridcolor=COLORS['grid'], zeroline=False)
    fig.update_yaxes(showgrid=True, gridcolor=COLORS['grid'], zeroline=False)
    if height:
        fig.update_layout(height=height)
    return fig


def confusion_pie(metrics: dict) -> go.Figure:
    labels = ['TP', 'FP', 'FN', 'TN']
    values = [metrics['tp'], metrics['fp'], metrics['fn'], metrics['tn']]
    colors = [COLORS['tp'], COLORS['fp'], COLORS['fn'], COLORS['tn']]
    fig = go.Figure(data=[go.Pie(labels=labels, values=values, hole=0.55, marker=dict(colors=colors))])
    fig.update_traces(textinfo='label+percent', textfont_size=13)
    fig.update_layout(title='Rozkład wyników', height=400)
    return _apply_layout(fig)


def confusion_heatmap(metrics: dict) -> go.Figure:
    z = [[metrics['tp'], metrics['fn']], [metrics['fp'], metrics['tn']]]
    fig = go.Figure(
        data=go.Heatmap(
            z=z,
            x=['Według analizatora: oszustwo', 'Według analizatora: OK'],
            y=['W rzeczywistości: oszustwo', 'W rzeczywistości: OK'],
            text=z,
            texttemplate='%{text}',
            colorscale=[[0, '#eff6ff'], [1, '#2563eb']],
            showscale=False,
        )
    )
    fig.update_layout(title='Macierz pomyłek', height=400)
    return _apply_layout(fig)


def accuracy_gauge(accuracy: float) -> go.Figure:
    fig = go.Figure(
        go.Indicator(
            mode='gauge+number',
            value=accuracy * 100,
            number={'suffix': '%', 'font': {'size': 36}},
            title={'text': 'Dokładność', 'font': {'size': 14}},
            gauge={
                'axis': {'range': [0, 100], 'tickwidth': 1},
                'bar': {'color': COLORS['primary'], 'thickness': 0.75},
                'bgcolor': '#ffffff',
                'borderwidth': 0,
                'steps': [
                    {'range': [0, 50], 'color': '#fee2e2'},
                    {'range': [50, 80], 'color': '#fef3c7'},
                    {'range': [80, 100], 'color': '#d1fae5'},
                ],
            },
        )
    )
    fig.update_layout(title='Dokładność', height=400)
    return _apply_layout(fig)


def rule_precision_chart(rule_metrics: pd.DataFrame) -> go.Figure | None:
    if rule_metrics.empty:
        return None
    chart = rule_metrics.dropna(subset=['precision']).copy()
    if chart.empty:
        return None
    fig = px.bar(
        chart,
        x='rule',
        y='precision',
        text=chart['precision'].map(lambda value: f'{value:.0%}'),
        color_discrete_sequence=[COLORS['primary']],
    )
    fig.update_traces(textposition='outside')
    fig.update_layout(showlegend=False, yaxis_tickformat='.0%', title='Precyzja dla reguły', height=300)
    return _apply_layout(fig)


def rule_volume_chart(rule_metrics: pd.DataFrame) -> go.Figure | None:
    if rule_metrics.empty:
        return None
    fig = px.bar(
        rule_metrics,
        x='rule',
        y=['tp', 'fp'],
        barmode='group',
        title='TP / FP dla reguły',
        color_discrete_map={'tp': COLORS['tp'], 'fp': COLORS['fp']},
    )
    fig.update_layout(height=300, legend_title_text='')
    return _apply_layout(fig)


def alarms_timeline(alarms: pd.DataFrame) -> go.Figure | None:
    if alarms.empty or 'eventUtcMs' not in alarms.columns:
        return None
    timeline = alarms.copy()
    timeline['time'] = pd.to_datetime(timeline['eventUtcMs'], unit='ms', utc=True)
    counts = timeline.set_index('time').resample('h').size().reset_index(name='count')
    if counts.empty:
        return None
    fig = px.area(counts, x='time', y='count', labels={'time': 'Czas', 'count': 'Liczba'}, color_discrete_sequence=[COLORS['primary']])
    fig.update_traces(line=dict(width=2))
    fig.update_layout(title='Alarmy w czasie', height=260)
    return _apply_layout(fig)


def alarms_by_type_chart(alarms: pd.DataFrame) -> go.Figure | None:
    if alarms.empty or 'types' not in alarms.columns:
        return None
    from data import normalize_types

    exploded = alarms['types'].apply(normalize_types).explode()
    counts = exploded.value_counts().reset_index()
    counts.columns = ['rule', 'count']
    fig = px.bar(counts, x='rule', y='count', color='count', labels={'rule': 'Reguła', 'count': 'Liczba'}, color_continuous_scale='Blues')
    fig.update_layout(showlegend=False, title='Alarmy dla typu reguły', height=260, coloraxis_showscale=False)
    return _apply_layout(fig)
