import json
import streamlit as st
import plotly.graph_objects as go
from kafka import KafkaProducer
from config import KAFKA_BOOTSTRAP, GENERATOR_TOPIC
from data import UserManager
from ui import apply_theme, sidebar_nav


@st.cache_resource
def get_producer():
    return KafkaProducer(
        bootstrap_servers=KAFKA_BOOTSTRAP,
        value_serializer=lambda v: json.dumps(v).encode("utf-8"),
    )


def send_to_kafka(payload):
    producer = get_producer()
    producer.send(GENERATOR_TOPIC, payload)
    producer.flush()


@st.cache_resource
def load_data():
    return UserManager()


def page_data(users):
    st.title("Dane płatnościowe")

    user_id = str(st.number_input("ID użytkownika", min_value=1, step=1))

    try:
        payments = users.get_payments(user_id)
        if not payments:
            st.info(f"Brak danych dla użytkownika {user_id}.")
            return
    except KeyError:
        st.info(f"Brak danych dla użytkownika {user_id}.")
        return

    fig = go.Figure()
    cards = set()

    for point in payments:
        card_id = point["customdata"]["cardId"]
        fig.add_trace(
            go.Scatter(
                x=[point["x"]],
                y=[point["y"]],
                mode="markers",
                marker={**point["marker"]},
                customdata=[[point["customdata"].get("amountPln")]],
                hovertemplate=(
                    "Godzina: %{x}<br>"
                    "Odległość od domu: %{y:.2f} km<br>"
                    "Kwota: %{customdata[0]:.2f} zł<br>"
                    "<extra></extra>"
                ),
                name=f'Karta {card_id}',
                showlegend=(card_id not in cards),
            )
        )
        cards.add(card_id)

    fig.update_layout(
        title=f"Użytkownik {user_id}",
        xaxis=dict(title="Godzina dnia", range=[0, 24]),
        yaxis=dict(title="Odległość od domu (km)", type="log", tickformat=".2~s", minor=dict(showgrid=True, gridcolor="rgba(200,200,200,0.3)")),
        legend=dict(x=1.12),
        height=700,
    )

    st.plotly_chart(fig, width='stretch')

    with st.expander("Surowe dane"):
        st.json([p.get("customdata") for p in payments], expanded=False)


def page_control(users):
    st.title("Sterowanie generatorem")

    raw_tab, random_tab, builder_tab = st.tabs(["Surowy JSON", "Losowa symulacja", "Generator komendy"])

    messages = ["simulate", "shutdown"]
    labels_message = {
        "simulate": "Zasymuluj dzień",
        "shutdown": "Zamknij symulator",
    }
    frauds = ["localMassWithdraws", "localBigWithdraw", "localWithdrawSpam", "globalWithdrawSpam"]
    labels_fraud = {
        "localMassWithdraws": "Lokalne masowe wypłaty",
        "localBigWithdraw": "Lokalna duża wypłata",
        "localWithdrawSpam": "Dużo lokalnych wypłat w podobnym czasie",
        "globalWithdrawSpam": "Dużo globalnych wypłat w podobnym czasie",
    }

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

    with random_tab:
        with st.form("random_tab"):
            days = st.number_input("Liczba dni", min_value=1, step=1)
            anomalies = st.number_input("Liczba anomalii na dzień", min_value=1, step=1)
            clicked = st.form_submit_button("Symuluj")

        if clicked:
            for _ in range(int(days)):
                payload = {"type": "simulate", "fraudCommands": [users.random_fraud(frauds) for _ in range(int(anomalies))]}
                send_to_kafka(payload)


    with builder_tab:
        if "fraud_commands" not in st.session_state:
            st.session_state.fraud_commands = []

        message_type = st.selectbox("Typ wiadomości", messages, format_func=lambda x: labels_message[x])
        with st.form("add_command"):
            user_id = st.number_input("ID użytkownika", min_value=1, step=1)
            card_id = st.number_input("ID karty", min_value=1, step=1)
            fraud_type = st.selectbox("Typ oszustwa", frauds, format_func=lambda x: labels_fraud[x])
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
        st.session_state.users = load_data()
    users = st.session_state.users

    page = sidebar_nav()

    if st.sidebar.button('Odśwież teraz', width='stretch', type='primary'):
        load_data.clear()
        st.session_state.pop("users", None)
        st.rerun()

    st.sidebar.metric('Użytkownicy w bazie', len(users.users))

    if page == 'Dane':
        page_data(users)
    else:
        page_control(users)


if __name__ == '__main__':
    main()
