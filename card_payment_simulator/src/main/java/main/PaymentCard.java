package main;

import org.bson.Document;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class PaymentCard {
    protected static long lastId = 0;

    protected final long cardId;
    protected final long userId;
    protected final long limitGr;

    protected long currentLimitGr;
    protected LocalDate lastPayment;

    protected PaymentCard(long cardId, long userId, long limitGr) {
        this.cardId = cardId;
        this.userId = userId;

        this.limitGr = limitGr;
        this.currentLimitGr = this.limitGr;
        this.lastPayment = LocalDate.MIN;
    }

    public PaymentCard(long userId, long limitGr) { this(++lastId, userId, limitGr); }

    public PaymentCard(Document serialized) {
        lastId = Math.max(lastId, serialized.getLong("cardId"));
        this(serialized.getLong("cardId"), serialized.getLong("userId"), serialized.getLong("limitGr"));
    }

    public void trustedWithdraw(long amountGr, LocalDateTime utcTime) {
        LocalDate utcDate = utcTime.toLocalDate();
        if (utcDate.isAfter(lastPayment)) {
            currentLimitGr = limitGr;
            lastPayment = utcDate;
        }

        currentLimitGr -= amountGr;
        while (currentLimitGr < 0) { currentLimitGr += 10000; }
    }

    public Document serialize() {
        return new Document()
            .append("cardId", cardId)
            .append("userId", userId)
            .append("limitGr", limitGr);
    }

    public long getCardId() { return cardId; }

    public long getUserId() { return userId; }

    public long getMaxLimitGr() { return limitGr; }

    public long getCurrentLimitGr() { return currentLimitGr; }

    public boolean canAfford(long amountGr) { return currentLimitGr > 0 && amountGr <= currentLimitGr; }
}
