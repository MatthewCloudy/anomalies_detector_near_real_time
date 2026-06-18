package main.model;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Anomaly {
    private long cardId;
    private long userId;
    private long eventUtcMs;
    private long detectedAtUtcMs;
    private List<AnomalyType> types;
    private String reason;
    private double score;
    private long amountGr;
    private long remainingLimitGr;
    private double latitude;
    private double longitude;
    private long localMsEpoch;

    public Anomaly() {}

    public Anomaly(long cardId, long userId, long eventUtcMs, long detectedAtUtcMs,
                   List<AnomalyType> types, String reason, double score,
                   long amountGr, long remainingLimitGr,
                   double latitude, double longitude,
                   long localMsEpoch) {
        this.cardId = cardId;
        this.userId = userId;
        this.eventUtcMs = eventUtcMs;
        this.detectedAtUtcMs = detectedAtUtcMs;
        this.types = types == null ? new ArrayList<>() : new ArrayList<>(types);
        this.reason = reason;
        this.score = score;
        this.amountGr = amountGr;
        this.remainingLimitGr = remainingLimitGr;
        this.latitude = latitude;
        this.longitude = longitude;
        this.localMsEpoch = localMsEpoch;
    }

    public long getCardId() {
        return cardId;
    }

    public long getUserId() {
        return userId;
    }

    public long getEventUtcMs() {
        return eventUtcMs;
    }

    public long getDetectedAtUtcMs() {
        return detectedAtUtcMs;
    }

    public List<AnomalyType> getTypes() {
        return types;
    }

    public String getReason() {
        return reason;
    }

    public double getScore() {
        return score;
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

    public static Anomaly fromJson(String json) {
        ObjectMapper mapper = new ObjectMapper();
        try {
            return mapper.readValue(json, Anomaly.class);
        } catch (JsonProcessingException e) {
            e.printStackTrace();
            return null;
        }
    }

    public String toJson() {
        ObjectMapper mapper = new ObjectMapper();
        try {
            return mapper.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            e.printStackTrace();
            return null;
        }
    }

    @Override
    public String toString() {
        return "Anomaly{" +
            "cardId=" + cardId +
            ", userId=" + userId +
            ", eventUtcMs=" + eventUtcMs +
            ", detectedAtUtcMs=" + detectedAtUtcMs +
            ", types=" + types +
            ", reason='" + reason + '\'' +
            ", score=" + score +
            ", amountGr=" + amountGr +
            ", remainingLimitGr=" + remainingLimitGr +
            ", latitude=" + latitude +
            ", longitude=" + longitude +
            ", localMsEpoch=" + localMsEpoch +
            '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Anomaly)) return false;
        Anomaly anomaly = (Anomaly) o;
        return cardId == anomaly.cardId &&
            userId == anomaly.userId &&
            eventUtcMs == anomaly.eventUtcMs &&
            detectedAtUtcMs == anomaly.detectedAtUtcMs &&
            Double.compare(anomaly.score, score) == 0 &&
            amountGr == anomaly.amountGr &&
            remainingLimitGr == anomaly.remainingLimitGr &&
            Double.compare(anomaly.latitude, latitude) == 0 &&
            Double.compare(anomaly.longitude, longitude) == 0 &&
            localMsEpoch == anomaly.localMsEpoch &&
            Objects.equals(types, anomaly.types) &&
            Objects.equals(reason, anomaly.reason);
    }

    @Override
    public int hashCode() {
        return Objects.hash(cardId, userId, eventUtcMs, detectedAtUtcMs, types, reason, score,
            amountGr, remainingLimitGr, latitude, longitude, localMsEpoch);
    }
}
