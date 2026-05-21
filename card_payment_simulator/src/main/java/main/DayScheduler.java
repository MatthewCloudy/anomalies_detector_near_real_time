package main;

import org.bson.Document;

import java.time.DayOfWeek;
import java.time.LocalDate;

import static main.Locations.*;

public class DayScheduler {
    public record Day(LocalDate date, DayType type, Location location) {}

    protected record SpecialDay(DayType type, Location location, LocalDate until) {}
    protected SpecialDay specialDay;

    protected Location homeLocation;
    protected Location workLocation;
    protected final boolean isEmployed;

    protected final double travelChance;
    protected final int travelLength;
    protected final double globalTravelChance;

    protected final double businessTripChance;
    protected final int businessTripLength;
    protected final double globalBusinessTripChance;

    protected Day buildNormalDay(LocalDate date) {
        boolean isWorkday =
            isEmployed
            && date.getDayOfWeek() != DayOfWeek.SATURDAY
            && date.getDayOfWeek() != DayOfWeek.SUNDAY;

        return isWorkday
            ? new Day(date, DayType.WORK, workLocation)
            : new Day(date, DayType.NONE, homeLocation);
    }

    protected Day buildSpecialDay(LocalDate date) {
        return new Day(date, specialDay.type(), specialDay.location());
    }

    public DayScheduler(boolean isEmployed, Location home, double travelChance, int travelLength, double globalTravelChance,
                        double businessTripChance, int businessTripLength, double globalBusinessTripChance) {
        this.isEmployed = isEmployed;
        this.homeLocation = home;
        this.workLocation = nearestPolishCity(home);

        this.travelChance = travelChance;
        this.travelLength = travelLength;
        this.globalTravelChance = globalTravelChance;

        this.businessTripChance = businessTripChance;
        this.businessTripLength = businessTripLength;
        this.globalBusinessTripChance = globalBusinessTripChance;
    }

    public DayScheduler(Document serialized) {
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

    public Day scheduleTravelDay(LocalDate date) {
        Location[] pool = Rng.chance(globalTravelChance)
            ? GLOBAL_TRAVEL_DESTINATIONS
            : POLISH_TRAVEL_DESTINATIONS;

        LocalDate until = date.plusDays(travelLength - 1);

        specialDay = new SpecialDay(DayType.TRAVEL, Rng.pick(pool), until);
        return buildSpecialDay(date);
    }

    public Day scheduleBusinessTripDay(LocalDate date) {
        Location[] pool = Rng.chance(globalBusinessTripChance)
            ? GLOBAL_CITIES
            : POLISH_CITIES;

        LocalDate until = date.plusDays(businessTripLength - 1);

        specialDay = new SpecialDay(DayType.BUSINESS_TRIP, Rng.pick(pool), until);
        return buildSpecialDay(date);
    }

    public Day scheduleDay(LocalDate date) {
        if (specialDay != null && date.isAfter(specialDay.until())) { specialDay = null; }

        if (specialDay != null) { return buildSpecialDay(date); }

        boolean isMonday = date.getDayOfWeek() == DayOfWeek.MONDAY; // event generation only on Mondays

        if      (isMonday && Rng.chance(travelChance))       { return scheduleTravelDay(date); }
        else if (isMonday && Rng.chance(businessTripChance)) { return scheduleBusinessTripDay(date); }
        return buildNormalDay(date);
    }

    public Document serialize() {
        return new Document()
            .append("isEmployed", isEmployed)
            .append("home", homeLocation.serialize())
            .append("travelChance", travelChance)
            .append("travelLength", travelLength)
            .append("globalTravelChance", globalTravelChance)
            .append("businessTripChance", businessTripChance)
            .append("businessTripLength", businessTripLength)
            .append("globalBusinessTripChance", globalBusinessTripChance);
    }
}
