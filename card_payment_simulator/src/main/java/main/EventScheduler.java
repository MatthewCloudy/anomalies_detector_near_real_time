package main;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;

import static main.Locations.*;

public class EventScheduler {
    public record Event (EventType type, Location location) {}

    private static final Random RANDOM = new Random();

    private final boolean isEmployed;
    private final Event eventNone;
    private final Event eventWork;

    private Event event;
    private LocalDate until;

    private final double anyTravelChance;
    private final int travelsLength;
    private final double globalTravelChance;

    private final double anyBusinessTripChance;
    private final int businessTripLength;
    private final double globalBusinessTripChance;

    private static int selectOption(int[] options) {
        return options[RANDOM.nextInt(options.length)];
    }

    private static double settleChance(double base) {
        if (base == 0.0) return 0.0;
        return Math.clamp(RANDOM.nextGaussian() * 0.25 + base, 0.0, 1.0);
    }

    private void resetEvent(LocalDate date) {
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

        this.anyTravelChance          = settleChance((double) selectOption(travels) / 52.0d);
        this.travelsLength            = selectOption(travelsLengths);
        this.globalTravelChance       = settleChance(globalTravelChance);
        this.anyBusinessTripChance    = settleChance((double) selectOption(businessTrips) / 52.0d);
        this.businessTripLength       = selectOption(businessTripLengths);
        this.globalBusinessTripChance = settleChance(globalBusinessTripChance);
    }

    public Event getEvent(LocalDate date) {
        if (!date.isAfter(until)) { return event; }
        resetEvent(date);

        // event generation only on mondays
        if (date.getDayOfWeek() != DayOfWeek.MONDAY) { return event; }

        if (RANDOM.nextDouble() < anyTravelChance) {
            until = date.plusDays(travelsLength - 1);
            Location[] pool = RANDOM.nextDouble() < globalTravelChance
                ? GLOBAL_TRAVEL_DESTINATIONS
                : POLISH_TRAVEL_DESTINATIONS;
            event = new Event(EventType.TRAVEL, pool[RANDOM.nextInt(pool.length)]);
        }
        else if (RANDOM.nextDouble() < anyBusinessTripChance) {
            until = date.plusDays(businessTripLength - 1);
            Location[] pool = RANDOM.nextDouble() < globalBusinessTripChance
                ? GLOBAL_CITIES
                : POLISH_CITIES;
            event = new Event(EventType.BUSINESS_TRIP, pool[RANDOM.nextInt(pool.length)]);
        }

        return event;
    }
}
