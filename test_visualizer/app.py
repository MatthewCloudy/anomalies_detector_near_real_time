import json
import streamlit as st
import plotly.graph_objects as go
from kafka import KafkaProducer, KafkaConsumer
from config import KAFKA_BOOTSTRAP, GENERATOR_TOPIC, VISUALIZER_TOPIC
from data import load_users
from ui import apply_theme, render_refresh_controls, sidebar_nav


@st.cache_resource
def get_producer():
    return KafkaProducer(
        bootstrap_servers=KAFKA_BOOTSTRAP,
        value_serializer=lambda v: json.dumps(v).encode("utf-8"),
    )


@st.cache_resource
def get_consumer():
    consumer = KafkaConsumer(
        VISUALIZER_TOPIC,
        bootstrap_servers=KAFKA_BOOTSTRAP,
        value_deserializer=lambda x: json.loads(x.decode("utf-8")),
        auto_offset_reset="latest",
        enable_auto_commit=False,
    )
    return consumer


@st.cache_data(ttl=5, show_spinner=False)
def load_data():
    return load_users()


def pull_new_payments(users):
    records = get_consumer().poll(timeout_ms=50)
    for _, messages in records.items():
        for msg in messages:
            payment = msg.value
            user_id = str(payment["userId"])

            if user_id in users:
                users[user_id].insert_payment(payment)


def page_data(users):
    st.title("Dane płatnościowe")

    user_id = str(st.number_input("User ID", min_value=1, step=1))

    try:
        payments = users[user_id].get_payments()
    except KeyError:
        st.info(f"Brak danych dla użytkownika {user_id}. Dane pojawią się automatycznie po odebraniu płatności.")
        return

    if not payments:
        st.info(f"Brak danych dla użytkownika {user_id}. Dane pojawią się automatycznie po odebraniu płatności.")
    else:
        fig = go.Figure()

        for point in payments:
            fig.add_trace(
                go.Scatter(
                    x=[point["x"]],
                    y=[point["y"]],
                    mode="markers",
                    marker=point["marker"],
                    customdata=[point.get("customdata")],
                    hovertemplate=(
                        "Godzina: %{x}<br>"
                        "Kwota: %{y:.2f} PLN<br>"
                        "<extra></extra>"
                    ),
                    name=f"Karta {point["customdata"]["cardId"]}",
                    showlegend=True,
                )
            )

        fig.update_layout(
            title=f"Użytkownik {user_id}",
            yaxis_title="Kwota PLN",
            yaxis=dict(type="log", tickformat=".2~s", minor=dict(showgrid=True, gridcolor="rgba(200,200,200,0.3)")),
            height=700,
        )

        st.plotly_chart(fig, use_container_width=True)

        with st.expander("Surowe dane"):
            st.json([p.get("customdata") for p in payments[-20:]], expanded=False,)


def send_to_kafka(payload: dict):
    producer = get_producer()
    producer.send(GENERATOR_TOPIC, payload)
    producer.flush()


def page_control():
    st.title("Sterowanie generatorem")

    raw_tab, builder_tab = st.tabs(["Surowy JSON", "Generator komendy"])

    with raw_tab:
        with st.form("raw_json_form"):
            raw = st.text_area("JSON", height=250, placeholder='[{"type": "simulate", "fraudCommands": []}]',)
            submitted = st.form_submit_button("Wyślij")

        if submitted:
            try:
                payload = json.loads(raw)
                for item in payload:
                    send_to_kafka(item)
                st.success(f"Wysłano {len(payload)} wiadomości")
                st.json(payload)

            except Exception as e:
                st.error(str(e))

    with builder_tab:
        if "fraud_commands" not in st.session_state:
            st.session_state.fraud_commands = []

        message_type = st.selectbox("Typ wiadomości", ["simulate", "shutdown"])
        frauds = ["globalMassWithdraws", "localMassWithdraws"]

        with st.form("add_command"):
            user_id = st.number_input("User ID", min_value=1, step=1)
            card_id = st.number_input("Card ID", min_value=1, step=1)
            fraud_type = st.selectbox("Typ oszustwa", frauds)
            add_clicked = st.form_submit_button("Dodaj komendę")

        if add_clicked:
            st.session_state.fraud_commands.append(
                {
                    "type": fraud_type,
                    "userId": int(user_id),
                    "cardId": int(card_id),
                }
            )

        st.subheader("Aktualna lista")

        for idx, cmd in enumerate(st.session_state.fraud_commands):
            col1, col2 = st.columns([10, 1])

            with col1:
                st.json(cmd)

            with col2:
                if st.button("X", key=f"del_{idx}"):
                    st.session_state.fraud_commands.pop(idx)
                    st.rerun()

        col1, col2 = st.columns(2)

        with col1:
            if st.button("Wyczyść listę"):
                st.session_state.fraud_commands = []
                st.rerun()

        with col2:
            if st.button("Wyślij"):
                if message_type == "shutdown":
                    payload = {"type": "shutdown"}
                else:
                    payload = {"type": "simulate", "fraudCommands": st.session_state.fraud_commands,}
                send_to_kafka(payload)
                st.success("Wysłano")
                st.json(payload)


def main() -> None:
    st.set_page_config(
        page_title="Wizualizator generacji",
        page_icon="💳",
        layout="wide",
        initial_sidebar_state="expanded",
    )
    apply_theme()

    if "users" not in st.session_state:
        st.session_state.users = load_users()

    users = st.session_state.users
    pull_new_payments(users)

    refresh_count = render_refresh_controls()
    if refresh_count > 0:
        load_data.clear()

    page = sidebar_nav()

    if st.sidebar.button('Odśwież teraz', use_container_width=True, type='primary'):
        load_data.clear()
        st.rerun()

    st.sidebar.metric('Użytkownicy w bazie', len(users))

    if page == 'Dane':
        page_data(users)
    else:
        page_control()


if __name__ == '__main__':
    main()
