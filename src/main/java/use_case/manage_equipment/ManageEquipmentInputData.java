package use_case.manage_equipment;

import entity.TelescopeEquipment;

/**
 * Immutable input data for creating or updating a {@link TelescopeEquipment} profile.
 */
public final class ManageEquipmentInputData {

    private final String id;
    private final String name;
    private final double apertureMm;
    private final double focalLengthMm;
    private final double eyepieceFocalLengthMm;
    private final double eyepieceAfovDeg;

    /**
     * Constructs input data for creating or editing a telescope equipment profile.
     *
     * @param id optional existing equipment ID (blank or {@code null} creates a new profile)
     * @param name equipment profile name
     * @param apertureMm telescope aperture in millimetres
     * @param focalLengthMm telescope focal length in millimetres
     * @param eyepieceFocalLengthMm eyepiece focal length in millimetres
     * @param eyepieceAfovDeg eyepiece apparent field of view in degrees
     */
    public ManageEquipmentInputData(String id,
                                    String name,
                                    double apertureMm,
                                    double focalLengthMm,
                                    double eyepieceFocalLengthMm,
                                    double eyepieceAfovDeg) {
        this.id = id;
        this.name = name;
        this.apertureMm = apertureMm;
        this.focalLengthMm = focalLengthMm;
        this.eyepieceFocalLengthMm = eyepieceFocalLengthMm;
        this.eyepieceAfovDeg = eyepieceAfovDeg;
    }

    /**
     * Constructs input data for a new equipment profile with default eyepiece AFOV.
     *
     * @param name equipment profile name
     * @param apertureMm telescope aperture in millimetres
     * @param focalLengthMm telescope focal length in millimetres
     * @param eyepieceFocalLengthMm eyepiece focal length in millimetres
     */
    public ManageEquipmentInputData(String name,
                                    double apertureMm,
                                    double focalLengthMm,
                                    double eyepieceFocalLengthMm) {
        this(null, name, apertureMm, focalLengthMm, eyepieceFocalLengthMm,
                TelescopeEquipment.DEFAULT_EYEPIECE_AFOV_DEG);
    }

    /**
     * Returns the optional existing profile ID, or {@code null} when creating a new profile.
     *
     * @return profile ID or {@code null}
     */
    public String getId() {
        return id;
    }

    /**
     * Returns the equipment profile name.
     *
     * @return equipment name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the aperture in millimetres.
     *
     * @return aperture in millimetres
     */
    public double getApertureMm() {
        return apertureMm;
    }

    /**
     * Returns the telescope focal length in millimetres.
     *
     * @return telescope focal length in millimetres
     */
    public double getFocalLengthMm() {
        return focalLengthMm;
    }

    /**
     * Returns the eyepiece focal length in millimetres.
     *
     * @return eyepiece focal length in millimetres
     */
    public double getEyepieceFocalLengthMm() {
        return eyepieceFocalLengthMm;
    }

    /**
     * Returns the eyepiece apparent field of view in degrees.
     *
     * @return eyepiece AFOV in degrees
     */
    public double getEyepieceAfovDeg() {
        return eyepieceAfovDeg;
    }
}
