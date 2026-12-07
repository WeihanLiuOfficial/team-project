package use_case.predict_passes;

import entity.SatellitePass;

import java.util.List;
import java.util.Objects;

/**
 * Results of a successful pass prediction request.
 */
public final class PredictPassesOutputData {
    private final List<SatellitePass> passes;
    private final double latitude;
    private final double longitude;
    private final double altitudeMeters;

    /** Copies prediction results with the default observer coordinates of zero. */
    public PredictPassesOutputData(List<SatellitePass> passes) {
        this(passes, 0, 0, 0);
    }

    /** Copies prediction results together with the location used for the search. */
    public PredictPassesOutputData(List<SatellitePass> passes, double latitude,
                                   double longitude, double altitudeMeters) {
        Objects.requireNonNull(passes, "Pass list must not be null.");
        this.passes = List.copyOf(passes);
        this.latitude = latitude;
        this.longitude = longitude;
        this.altitudeMeters = altitudeMeters;
    }

    public List<SatellitePass> getPasses() {
        return passes;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public double getAltitudeMeters() {
        return altitudeMeters;
    }
}
