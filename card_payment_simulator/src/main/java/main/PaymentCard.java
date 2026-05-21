package main;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;

public class PaymentCard {
    protected static final HashMap<Long, PaymentCard> REGISTRY = new HashMap<>();
    protected static long lastId = 0;

    protected final long cardId;
    protected final long ownerId;
    protected final long limitGr;

    protected long currentLimitGr;
    protected LocalDate lastPayment;

    public PaymentCard(long ownerId, long limitGr) {
        this.cardId = ++lastId;
        this.ownerId = ownerId;
        REGISTRY.put(this.cardId, this);

        this.limitGr = limitGr;
        this.currentLimitGr = this.limitGr;
        this.lastPayment = LocalDate.MIN;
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

    public long getId() { return cardId; }

    public long getOwnerId() { return ownerId; }

    public long getMaxLimitGr() { return limitGr; }

    public long getCurrentLimitGr() { return currentLimitGr; }

    public static PaymentCard getCard(long id) { return REGISTRY.get(id); }

    public boolean hasCard(long id) { return REGISTRY.containsKey(id); }

    public boolean canAfford(long amountGr) { return amountGr <= currentLimitGr; }

    public static void unregisterAll() { REGISTRY.clear(); }
}
