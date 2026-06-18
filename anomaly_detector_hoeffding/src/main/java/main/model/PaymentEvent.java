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
    private Boolean isFraud;
    private Boolean groundTruth;

    public PaymentEvent() {}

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

    public Boolean getIsFraud() {
        return isFraud;
    }

    public Boolean getGroundTruth() {
        return groundTruth;
    }

    public boolean isLabeledFraud() {
        return Boolean.TRUE.equals(isFraud) || Boolean.TRUE.equals(groundTruth);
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
