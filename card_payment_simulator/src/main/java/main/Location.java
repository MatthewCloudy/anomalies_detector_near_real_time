package main;

import org.bson.Document;

import java.time.LocalDateTime;

public class Location {
    protected final double latitude;
    protected final double longitude;
    protected final double timezoneOffset;

    public Location() {
        this.latitude = Rng.uniform(-90.0d, 90.0d);
        this.longitude = Rng.uniform(-180.0d, 180.0d);
        this.timezoneOffset = Math.round(longitude / 15.0d);
    }

    public Location(double latitude, double longitude, double timezoneOffset) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.timezoneOffset = timezoneOffset;
    }

    public Location(Location center, double stdevLat, double stdevLon) {
        this.latitude = Rng.gauss(center.latitude, stdevLat);
        this.longitude = Rng.gauss(center.longitude, stdevLon);
        this.timezoneOffset = center.timezoneOffset;
    }

    public Location(Location center) { this(center, 0.025d, 0.05d); }

    public Location(Location a, Location b, double timezoneOffset) {
        double minLat = Math.min(a.latitude, b.latitude);
        double maxLat = Math.max(a.latitude, b.latitude);

        double minLon = Math.min(a.longitude, b.longitude);
        double maxLon = Math.max(a.longitude, b.longitude);

        this.latitude = Rng.uniform(minLat, maxLat);
        this.longitude = Rng.uniform(minLon, maxLon);
        this.timezoneOffset = timezoneOffset;
    }

    public Location(Location a, Location b) { this(a, b, a.timezoneOffset); }

    public Location(Document serialized) {
        this(
            serialized.getDouble("latitude"),
            serialized.getDouble("longitude"),
            serialized.getDouble("timezoneOffset")
        );
    }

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

    public LocalDateTime localizeTime(LocalDateTime utcDateTime) {
        return utcDateTime.plusMinutes((long) timezoneOffset * 60);
    }

    public Document serialize() {
        return new Document()
            .append("latitude", latitude)
            .append("longitude", longitude)
            .append("timezoneOffset", timezoneOffset);
    }
}
