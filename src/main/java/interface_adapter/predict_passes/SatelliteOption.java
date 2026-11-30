package interface_adapter.predict_passes;

/**
 * Satellite choices available in the prediction screen.
 */
public enum SatelliteOption {
    ISS(25544, "ISS"),
    HUBBLE(20580, "Hubble"),
    TIANGONG(48274, "Tiangong");

    private final int satelliteId;
    private final String displayName;

    SatelliteOption(int satelliteId, String displayName) {
        this.satelliteId = satelliteId;
        this.displayName = displayName;
    }

    public int getSatelliteId() {
        return satelliteId;
    }

    @Override
    public String toString() {
        return displayName;
    }
}