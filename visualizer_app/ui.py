import streamlit as st
from datetime import datetime

APP_CSS = """
<style>
    @import url('https://fonts.googleapis.com/css2?family=DM+Sans:ital,opsz,wght@0,9..40,400;0,9..40,500;0,9..40,600;0,9..40,700;1,9..40,400&display=swap');

    html, body, [class*="css"] {
        font-family: 'DM Sans', sans-serif;
    }

    .stApp {
        background: linear-gradient(180deg, #eef2ff 0%, #f8fafc 28%, #f1f5f9 100%);
    }

    [data-testid="stSidebar"] {
        background: #ffffff;
        border-right: 1px solid #e2e8f0;
        box-shadow: 4px 0 24px rgba(15, 23, 42, 0.04);
    }

    [data-testid="stSidebar"] > div:first-child {
        padding-top: 1.25rem;
    }

    [data-testid="stHeader"] {
        background: rgba(255,255,255,0.72);
        backdrop-filter: blur(8px);
    }

    div[data-testid="stMetric"] {
        background: #ffffff;
        border: 1px solid #e2e8f0;
        border-radius: 14px;
        padding: 0.75rem 1rem;
        box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
    }

    div[data-testid="stMetric"] label {
        color: #64748b !important;
        font-size: 0.78rem !important;
        font-weight: 600 !important;
        text-transform: uppercase;
        letter-spacing: 0.04em;
    }

    div[data-testid="stMetric"] [data-testid="stMetricValue"] {
        color: #0f172a !important;
        font-weight: 700 !important;
    }

    .brand-block {
        padding: 0.2rem 0.2rem 1rem 0.2rem;
        border-bottom: 1px solid #e2e8f0;
        margin-bottom: 1rem;
    }

    .brand-title {
        font-size: 1.35rem;
        font-weight: 700;
        color: #0f172a;
        margin: 0;
        line-height: 1.2;
    }

    .brand-sub {
        color: #64748b;
        font-size: 0.85rem;
        margin-top: 0.35rem;
    }

    .nav-hint {
        color: #94a3b8;
        font-size: 0.72rem;
        font-weight: 600;
        letter-spacing: 0.08em;
        text-transform: uppercase;
        margin: 0.75rem 0 0.35rem 0;
    }

    .status-pill {
        display: inline-flex;
        align-items: center;
        gap: 0.45rem;
        background: #ecfdf5;
        color: #047857;
        border: 1px solid #bbf7d0;
        border-radius: 999px;
        padding: 0.35rem 0.75rem;
        font-size: 0.8rem;
        font-weight: 600;
        margin-top: 0.5rem;
    }

    .status-dot {
        width: 8px;
        height: 8px;
        border-radius: 50%;
        background: #10b981;
        animation: pulse 2s infinite;
    }

    @keyframes pulse {
        0%, 100% { opacity: 1; }
        50% { opacity: 0.45; }
    }

    .page-header {
        background: #ffffff;
        border: 1px solid #e2e8f0;
        border-radius: 16px;
        padding: 1.25rem 1.5rem;
        margin-bottom: 1rem;
        box-shadow: 0 1px 3px rgba(15, 23, 42, 0.05);
    }

    .page-header h1 {
        margin: 0;
        font-size: 1.65rem;
        font-weight: 700;
        color: #0f172a;
    }

    .page-header p {
        margin: 0.35rem 0 0 0;
        color: #64748b;
        font-size: 0.95rem;
    }

    .section-card {
        background: #ffffff;
        border: 1px solid #e2e8f0;
        border-radius: 16px;
        padding: 1rem 1.15rem;
        margin-bottom: 0.85rem;
        box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
    }

    .section-title {
        font-size: 0.95rem;
        font-weight: 700;
        color: #334155;
        margin: 0 0 0.75rem 0;
    }

    .detail-grid {
        display: grid;
        grid-template-columns: 1fr 1fr;
        gap: 0.65rem 1rem;
    }

    .detail-item label {
        display: block;
        font-size: 0.72rem;
        font-weight: 600;
        color: #94a3b8;
        text-transform: uppercase;
        letter-spacing: 0.05em;
        margin-bottom: 0.15rem;
    }

    .detail-item span {
        font-size: 0.95rem;
        font-weight: 600;
        color: #0f172a;
    }

    .detail-item.full {
        grid-column: 1 / -1;
    }

    .tag {
        display: inline-block;
        background: #eff6ff;
        color: #1d4ed8;
        border: 1px solid #bfdbfe;
        border-radius: 999px;
        padding: 0.2rem 0.65rem;
        margin: 0.12rem 0.25rem 0.12rem 0;
        font-size: 0.78rem;
        font-weight: 600;
    }

    .map-shell {
        border: 1px solid #e2e8f0;
        border-radius: 14px;
        overflow: hidden;
        background: #f8fafc;
    }

    .kpi-row .stMetric {
        min-height: 88px;
    }

    div[data-testid="stDataFrame"] {
        border: 1px solid #e2e8f0;
        border-radius: 12px;
        overflow: hidden;
    }

    .stTabs [data-baseweb="tab-list"] {
        gap: 0.35rem;
    }

    .stTabs [data-baseweb="tab"] {
        background: #ffffff;
        border-radius: 10px;
        border: 1px solid #e2e8f0;
        padding: 0.45rem 0.9rem;
        font-weight: 600;
    }

    .legend-box {
        background: #f8fafc;
        border: 1px dashed #cbd5e1;
        border-radius: 12px;
        padding: 0.85rem 1rem;
        color: #475569;
        font-size: 0.88rem;
        line-height: 1.55;
    }
</style>
"""


def apply_theme() -> None:
    st.markdown(APP_CSS, unsafe_allow_html=True)


def render_brand() -> None:
    st.sidebar.markdown(
        """
        <div class="brand-block">
            <p class="brand-title">PSD Visualizer</p>
            <p class="brand-sub">Monitoring anomalii płatniczych</p>
        </div>
        """,
        unsafe_allow_html=True,
    )


def sidebar_nav() -> str:
    if 'page' not in st.session_state:
        st.session_state.page = 'Alarmy'

    render_brand()
    st.sidebar.markdown('<p class="nav-hint">Nawigacja</p>', unsafe_allow_html=True)

    col_a, col_b = st.sidebar.columns(2)
    with col_a:
        if st.button('Alarmy', use_container_width=True, type='primary' if st.session_state.page == 'Alarmy' else 'secondary'):
            st.session_state.page = 'Alarmy'
    with col_b:
        if st.button('Statystyki', use_container_width=True, type='primary' if st.session_state.page == 'Statystyki' else 'secondary'):
            st.session_state.page = 'Statystyki'

    st.sidebar.divider()
    return st.session_state.page


def render_refresh_controls() -> int:
    from streamlit_autorefresh import st_autorefresh

    count = st_autorefresh(interval=5000, limit=None, key='auto_refresh')
    st.sidebar.caption(f'Ostatnia aktualizacja: {datetime.now().strftime("%H:%M:%S")}')
    return count


def page_header(title: str, subtitle: str) -> None:
    st.markdown(
        f"""
        <div class="page-header">
            <h1>{title}</h1>
            <p>{subtitle}</p>
        </div>
        """,
        unsafe_allow_html=True,
    )


def section_card(title: str) -> None:
    st.markdown(f'<div class="section-card"><p class="section-title">{title}</p>', unsafe_allow_html=True)


def close_section_card() -> None:
    st.markdown('</div>', unsafe_allow_html=True)


def render_tags(types: list[str]) -> str:
    if not types:
        return '<span class="tag">brak typu</span>'
    return ''.join(f'<span class="tag">{item}</span>' for item in types)


def render_detail_grid(items: list[tuple[str, str, bool]]) -> str:
    cells = []
    for label, value, full_width in items:
        css = 'detail-item full' if full_width else 'detail-item'
        cells.append(f'<div class="{css}"><label>{label}</label><span>{value}</span></div>')
    return f'<div class="detail-grid">{"".join(cells)}</div>'
