package main;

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

    protected final double anyTravelChance;
    protected final int travelsLength;
    protected final double globalTravelChance;

    protected final double anyBusinessTripChance;
    protected final int businessTripLength;
    protected final double globalBusinessTripChance;

    protected static double settleChance(double base) {
        if (base == 0.0) return 0.0;
        return Math.clamp(Rng.gauss(base, 0.25), 0.0, 1.0);
    }

    protected void resetEvent(LocalDate date) {
        boolean isWorkday =
            isEmployed
            && date.getDayOfWeek() != DayOfWeek.SATURDAY
            && date.getDayOfWeek() != DayOfWeek.SUNDAY;

        event = isWorkday ? eventWork : eventNone;
        until = date;
    }

    public EventScheduler(boolean isEmployed, Location home, int[] travels, int[] travelsLengths, double globalTravelChance,
                          int[] businessTrips, int[] businessTripLengths, double globalBusinessTripChance) {
        this.isEmployed = isEmployed;
        this.eventNone = new Event(EventType.NONE, home);
        this.eventWork = new Event(EventType.WORK, nearestPolishCity(home));
        resetEvent(LocalDate.MIN);

        this.anyTravelChance          = settleChance((double) Rng.pick(travels) / 52.0d);
        this.travelsLength            = Rng.pick(travelsLengths);
        this.globalTravelChance       = settleChance(globalTravelChance);
        this.anyBusinessTripChance    = settleChance((double) Rng.pick(businessTrips) / 52.0d);
        this.businessTripLength       = Rng.pick(businessTripLengths);
        this.globalBusinessTripChance = settleChance(globalBusinessTripChance);
    }

    public Event getEvent(LocalDate date) {
        if (!date.isAfter(until)) { return event; }
        resetEvent(date);

        // event generation only on mondays
        if (date.getDayOfWeek() != DayOfWeek.MONDAY) { return event; }

        if (Rng.chance(anyTravelChance)) {
            until = date.plusDays(travelsLength - 1);
            Location[] pool = Rng.chance(globalTravelChance) ? GLOBAL_TRAVEL_DESTINATIONS : POLISH_TRAVEL_DESTINATIONS;
            event = new Event(EventType.TRAVEL, Rng.pick(pool));
        }
        else if (Rng.chance(anyBusinessTripChance)) {
            until = date.plusDays(businessTripLength - 1);
            Location[] pool = Rng.chance(globalBusinessTripChance) ? GLOBAL_CITIES : POLISH_CITIES;
            event = new Event(EventType.BUSINESS_TRIP, Rng.pick(pool));
        }

        return event;
    }
}
