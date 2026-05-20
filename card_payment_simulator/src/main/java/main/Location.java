package main;

import java.time.LocalDateTime;
import java.util.Random;

public class Location {
    protected static final Random RANDOM = new Random();

    protected final double latitude;
    protected final double longitude;
    protected final double timezoneOffset;

    public Location() {
        this.latitude = -90.0d + RANDOM.nextDouble() * 180.0d;
        this.longitude = -180.0d + RANDOM.nextDouble() * 360.0d;
        this.timezoneOffset = Math.round(longitude / 15.0d);
    }

    public Location(double latitude, double longitude, double timezoneOffset) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.timezoneOffset = timezoneOffset;
    }

    public Location(Location center, double stdevLat, double stdevLon) {
        this.latitude = center.latitude + RANDOM.nextGaussian() * stdevLat;
        this.longitude = center.longitude + RANDOM.nextGaussian() * stdevLon;
        this.timezoneOffset = center.timezoneOffset;
    }

    public Location(Location center) { this(center, 0.025d, 0.05d); }

    public Location(Location a, Location b, double timezoneOffset) {
        double minLat = Math.min(a.latitude, b.latitude);
        double maxLat = Math.max(a.latitude, b.latitude);

        double minLon = Math.min(a.longitude, b.longitude);
        double maxLon = Math.max(a.longitude, b.longitude);

        this.latitude = minLat + RANDOM.nextDouble() * (maxLat - minLat);
        this.longitude = minLon + RANDOM.nextDouble() * (maxLon - minLon);
        this.timezoneOffset = timezoneOffset;
    }

    public Location(Location a, Location b) { this(a, b, a.timezoneOffset); }

    public double getLatitude() { return latitude; }

    public double getLongitude() { return longitude; }

    public double distanceTo(Location other) {
        final double EARTH_RADIUS = 6371000.0d;

        double lat1 = Math.toRadians(this.latitude);
        double lon1 = Math.toRadians(this.longitude);

        double lat2 = Math.toRadians(other.latitude);
        double lon2 = Math.toRadians(other.longitude);

        double dLat = lat2 - lat1;
        double dLon = lon2 - lon1;

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                 + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS * c;
    }

    public LocalDateTime normalizeTime(LocalDateTime localDateTime) {
        return localDateTime.minusMinutes((long) timezoneOffset * 60);
    }

    public static Location randomPolishLocation() {
        return new Location(
            new Location(54.1, 14.5, 2),
            new Location(49.9, 23.2, 2)
        );
    }
}
