package interface_adapter.scan_hazards;

import entity.CelestialHazard;

/**
 * One asteroid as the screen shows it: every value is already formatted as text.
 *
 * <p>The row also keeps the close approach it shows, so that "Add to Watchlist" can save the
 * exact values instead of the rounded text. The view only passes the row on; it never reads it.
 */
public final class HazardRow {
    private final CelestialHazard hazard;
    private final String id;
    private final String name;
    private final String approachDate;
    private final String diameterMeters;
    private final String velocityKmPerSecond;
    private final String missDistanceLunar;
    private final String missDistanceKilometers;
    private final String nasaHazardous;
    private final String khi;
    private final String threatLevel;

    /**
     * Creates a display row. All text values are formatted, without units.
     */
    public HazardRow(CelestialHazard hazard, String id, String name, String approachDate,
                     String diameterMeters, String velocityKmPerSecond,
                     String missDistanceLunar, String missDistanceKilometers,
                     String nasaHazardous, String khi, String threatLevel) {
        this.hazard = hazard;
        this.id = id;
        this.name = name;
        this.approachDate = approachDate;
        this.diameterMeters = diameterMeters;
        this.velocityKmPerSecond = velocityKmPerSecond;
        this.missDistanceLunar = missDistanceLunar;
        this.missDistanceKilometers = missDistanceKilometers;
        this.nasaHazardous = nasaHazardous;
        this.khi = khi;
        this.threatLevel = threatLevel;
    }

    /** Returns the close approach shown in this row. */
    public CelestialHazard getHazard() {
        return hazard;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getApproachDate() {
        return approachDate;
    }

    public String getDiameterMeters() {
        return diameterMeters;
    }

    public String getVelocityKmPerSecond() {
        return velocityKmPerSecond;
    }

    public String getMissDistanceLunar() {
        return missDistanceLunar;
    }

    public String getMissDistanceKilometers() {
        return missDistanceKilometers;
    }

    /** Returns "Yes" if NASA flags the asteroid as potentially hazardous, otherwise "No". */
    public String getNasaHazardous() {
        return nasaHazardous;
    }

    public String getKhi() {
        return khi;
    }

    /** Returns the threat level name, e.g. "CRITICAL". */
    public String getThreatLevel() {
        return threatLevel;
    }
}
