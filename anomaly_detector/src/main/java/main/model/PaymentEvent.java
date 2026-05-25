package main.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

@JsonIgnoreProperties(ignoreUnknown = true)
public class PaymentEvent {
    private static final ObjectMapper MAPPER = new ObjectMapper()
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private long cardId;
    private long userId;
    private long amountGr;
    private long remainingLimitGr;
    private double latitude;
    private double longitude;
    private long localMsEpoch;
    private long utcMsEpoch;

    public PaymentEvent() {}

    public PaymentEvent(long cardId, long userId, long amountGr, long remainingLimitGr,
                        double latitude, double longitude, long localMsEpoch, long utcMsEpoch) {
        this.cardId = cardId;
        this.userId = userId;
        this.amountGr = amountGr;
        this.remainingLimitGr = remainingLimitGr;
        this.latitude = latitude;
        this.longitude = longitude;
        this.localMsEpoch = localMsEpoch;
        this.utcMsEpoch = utcMsEpoch;
    }

    public long getCardId() {
        return cardId;
    }

    public long getUserId() {
        return userId;
    }

    public long getAmountGr() {
        return amountGr;
    }

    public long getRemainingLimitGr() {
        return remainingLimitGr;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public long getLocalMsEpoch() {
        return localMsEpoch;
    }

    public long getUtcMsEpoch() {
        return utcMsEpoch;
    }

    public static PaymentEvent fromJson(String json) {
        try {
            return MAPPER.readValue(json, PaymentEvent.class);
        } catch (JsonProcessingException e) {
            e.printStackTrace();
            return null;
        }
    }
}
