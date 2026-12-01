package use_case.plan_session;

import java.util.Objects;

/**
 * Immutable sky-condition snapshot using 7Timer! ASTRO forecast scales
 * (lower index values represent better astronomical viewing conditions).
 */
public final class SkyConditions {

    /** Best possible index on all 7Timer! ASTRO quality scales. */
    public static final int MIN_INDEX = 1;

    /** Worst cloud cover index (94%-100% overcast). */
    public static final int MAX_CLOUD_COVER = 9;

    /** Worst atmospheric seeing index (> 2.5 arcseconds). */
    public static final int MAX_SEEING = 8;

    /** Worst atmospheric transparency index (> 1.0 mag/airmass). */
    public static final int MAX_TRANSPARENCY = 8;

    private static final int CLEAR_CLOUD_THRESHOLD = 2;
    private static final int PARTLY_CLOUDY_THRESHOLD = 5;

    private final int cloudCover;
    private final int seeing;
    private final int transparency;

    /**
     * Constructs a validated {@code SkyConditions} snapshot.
     *
     * @param cloudCover 7Timer! cloud cover index in {@code [1, 9]}
     * @param seeing 7Timer! seeing index in {@code [1, 8]}
     * @param transparency 7Timer! transparency index in {@code [1, 8]}
     * @throws IllegalArgumentException if any index is outside its valid 7Timer! range
     */
    public SkyConditions(int cloudCover, int seeing, int transparency) {
        validateRange(cloudCover, MIN_INDEX, MAX_CLOUD_COVER, "Cloud cover");
        validateRange(seeing, MIN_INDEX, MAX_SEEING, "Seeing");
        validateRange(transparency, MIN_INDEX, MAX_TRANSPARENCY, "Transparency");
        this.cloudCover = cloudCover;
        this.seeing = seeing;
        this.transparency = transparency;
    }

    /**
     * Returns the raw 7Timer! cloud cover index ({@code 1-9}).
     *
     * @return cloud cover index
     */
    public int getCloudCover() {
        return cloudCover;
    }

    /**
     * Returns the raw 7Timer! astronomical seeing index ({@code 1-8}).
     *
     * @return seeing index
     */
    public int getSeeing() {
        return seeing;
    }

    /**
     * Returns the raw 7Timer! atmospheric transparency index ({@code 1-8}).
     *
     * @return transparency index
     */
    public int getTransparency() {
        return transparency;
    }

    /**
     * Returns normalized cloud quality in {@code [0.0, 1.0]} ({@code 1.0} is clearest).
     *
     * @return normalized cloud quality
     */
    public double getCloudQuality() {
        return (MAX_CLOUD_COVER - cloudCover) / (double) (MAX_CLOUD_COVER - MIN_INDEX);
    }

    /**
     * Returns normalized seeing quality in {@code [0.0, 1.0]} ({@code 1.0} is steadiest).
     *
     * @return normalized seeing quality
     */
    public double getSeeingQuality() {
        return (MAX_SEEING - seeing) / (double) (MAX_SEEING - MIN_INDEX);
    }

    /**
     * Returns normalized transparency quality in {@code [0.0, 1.0]} ({@code 1.0} is clearest).
     *
     * @return normalized transparency quality
     */
    public double getTransparencyQuality() {
        return (MAX_TRANSPARENCY - transparency) / (double) (MAX_TRANSPARENCY - MIN_INDEX);
    }

    /**
     * Formats a concise human-readable sky summary suitable for banners and saved sessions.
     *
     * @return formatted sky summary string
     */
    public String getSummary() {
        String conditionLabel;
        if (cloudCover <= CLEAR_CLOUD_THRESHOLD) {
            conditionLabel = "Clear skies";
        } else if (cloudCover <= PARTLY_CLOUDY_THRESHOLD) {
            conditionLabel = "Partly cloudy";
        } else {
            conditionLabel = "Mostly cloudy";
        }
        return conditionLabel + " (cloud " + cloudCover + "/" + MAX_CLOUD_COVER
                + ", seeing " + seeing + "/" + MAX_SEEING
                + ", transparency " + transparency + "/" + MAX_TRANSPARENCY + ")";
    }

    private static void validateRange(int value, int min, int max, String fieldName) {
        if (value < min || value > max) {
            throw new IllegalArgumentException(
                    fieldName + " index must be between " + min + " and " + max
                            + ", got: " + value);
        }
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SkyConditions)) {
            return false;
        }
        SkyConditions that = (SkyConditions) other;
        return cloudCover == that.cloudCover
                && seeing == that.seeing
                && transparency == that.transparency;
    }

    @Override
    public int hashCode() {
        return Objects.hash(cloudCover, seeing, transparency);
    }

    @Override
    public String toString() {
        return "SkyConditions{"
                + "cloudCover=" + cloudCover
                + ", seeing=" + seeing
                + ", transparency=" + transparency
                + '}';
    }
}
