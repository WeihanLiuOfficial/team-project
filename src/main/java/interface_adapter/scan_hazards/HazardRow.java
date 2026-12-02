package interface_adapter.scan_hazards;

/**
 * One asteroid as the screen shows it: every value is already formatted as text.
 */
public final class HazardRow {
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
     * Creates a display row. All values are formatted text without units.
     */
    public HazardRow(String id, String name, String approachDate, String diameterMeters,
                     String velocityKmPerSecond, String missDistanceLunar,
                     String missDistanceKilometers, String nasaHazardous, String khi,
                     String threatLevel) {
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
