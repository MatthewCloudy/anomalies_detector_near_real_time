package main;

import org.bson.Document;

import java.time.DayOfWeek;
import java.time.LocalDate;

import static main.Locations.*;

public class EventScheduler {
    public record Event (EventType type, Location location) {}

    protected final boolean isEmployed;
    protected final Event eventNone;
    protected final Event eventWork;

    protected Event event;
    protected LocalDate until;

    protected final double travelChance;
    protected final int travelLength;
    protected final double globalTravelChance;

    protected final double businessTripChance;
    protected final int businessTripLength;
    protected final double globalBusinessTripChance;

    protected void resetEvent(LocalDate date) {
        boolean isWorkday =
            isEmployed
            && date.getDayOfWeek() != DayOfWeek.SATURDAY
            && date.getDayOfWeek() != DayOfWeek.SUNDAY;

        event = isWorkday ? eventWork : eventNone;
        until = date;
    }

    public EventScheduler(boolean isEmployed, Location home, double travelChance, int travelLength, double globalTravelChance,
                          double businessTripChance, int businessTripLength, double globalBusinessTripChance) {
        this.isEmployed = isEmployed;
        this.eventNone = new Event(EventType.NONE, home);
        this.eventWork = new Event(EventType.WORK, nearestPolishCity(home));
        resetEvent(LocalDate.MIN);

        this.travelChance = travelChance;
        this.travelLength = travelLength;
        this.globalTravelChance = globalTravelChance;
        this.businessTripChance = businessTripChance;
        this.businessTripLength = businessTripLength;
        this.globalBusinessTripChance = globalBusinessTripChance;
    }

    public EventScheduler(Document serialized) {
        this(
            serialized.getBoolean("isEmployed"),
            new Location(serialized.get("home", Document.class)),
            serialized.getDouble("travelChance"),
            serialized.getInteger("travelLength"),
            serialized.getDouble("globalTravelChance"),
            serialized.getDouble("businessTripChance"),
            serialized.getInteger("businessTripLength"),
            serialized.getDouble("globalBusinessTripChance")
        );
    }

    public Event getEvent(LocalDate date) {
        if (!date.isAfter(until)) { return event; }
        resetEvent(date);

        // event generation only on mondays
        if (date.getDayOfWeek() != DayOfWeek.MONDAY) { return event; }

        if (Rng.chance(travelChance)) {
            until = date.plusDays(travelLength - 1);
            Location[] pool = Rng.chance(globalTravelChance) ? GLOBAL_TRAVEL_DESTINATIONS : POLISH_TRAVEL_DESTINATIONS;
            event = new Event(EventType.TRAVEL, Rng.pick(pool));
        }
        else if (Rng.chance(businessTripChance)) {
            until = date.plusDays(businessTripLength - 1);
            Location[] pool = Rng.chance(globalBusinessTripChance) ? GLOBAL_CITIES : POLISH_CITIES;
            event = new Event(EventType.BUSINESS_TRIP, Rng.pick(pool));
        }

        return event;
    }

    public Document serialize() {
        return new Document()
            .append("isEmployed", isEmployed)
            .append("home", eventNone.location.serialize())
            .append("travelChance", travelChance)
            .append("travelLength", travelLength)
            .append("globalTravelChance", globalTravelChance)
            .append("businessTripChance", businessTripChance)
            .append("businessTripLength", businessTripLength)
            .append("globalBusinessTripChance", globalBusinessTripChance);
    }
}
