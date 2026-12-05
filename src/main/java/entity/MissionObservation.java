package entity;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.Instant;

/** Immutable metadata for a Curiosity photograph, independent of its data source. */
public final class MissionObservation {
    private final String photoId;
    private final int sol;
    private final String camera;
    private final Instant dateTaken;
    private final String imageUrl;

    /**
     * Creates photo metadata without downloading the image.
     *
     * @param photoId stable, nonblank photo identifier
     * @param sol non-negative Martian mission day
     * @param camera nonblank camera identifier, without API-specific restrictions
     * @param dateTaken nonnull capture timestamp
     * @param imageUrl absolute HTTP(S) image address with a host
     * @throws IllegalArgumentException if a required value is missing or invalid
     */
    public MissionObservation(String photoId, int sol, String camera,
                              Instant dateTaken, String imageUrl) {
        this.photoId = requireText(photoId, "Photo ID");
        if (sol < 0) {
            throw new IllegalArgumentException("Sol must be non-negative.");
        }
        this.sol = sol;
        this.camera = requireText(camera, "Camera");
        if (dateTaken == null) {
            throw new IllegalArgumentException("Capture date is required.");
        }
        this.dateTaken = dateTaken;
        this.imageUrl = validateImageUrl(imageUrl);
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank.");
        }
        return value.strip();
    }

    private static String validateImageUrl(String value) {
        String normalized = requireText(value, "Image URL");
        try {
            URI uri = new URI(normalized);
            boolean http = "http".equalsIgnoreCase(uri.getScheme());
            boolean https = "https".equalsIgnoreCase(uri.getScheme());
            if ((!http && !https) || uri.getHost() == null) {
                throw new IllegalArgumentException("Image URL must have an HTTP(S) host.");
            }
        }
        catch (URISyntaxException exception) {
            throw new IllegalArgumentException("Image URL is malformed.", exception);
        }
        return normalized;
    }

    /**
     * Returns the stripped stable photo identifier.
     *
     * @return the stripped stable photo identifier
     */
    public String getPhotoId() {
        return photoId;
    }

    /**
     * Returns the non-negative Martian mission day.
     *
     * @return the non-negative Martian mission day
     */
    public int getSol() {
        return sol;
    }

    /**
     * Returns the stripped camera identifier.
     *
     * @return the stripped camera identifier
     */
    public String getCamera() {
        return camera;
    }

    /**
     * Returns the immutable capture timestamp.
     *
     * @return the immutable capture timestamp
     */
    public Instant getDateTaken() {
        return dateTaken;
    }

    /**
     * Returns the stripped image address, with its original scheme preserved.
     *
     * @return the stripped image address, with its original scheme preserved
     */
    public String getImageUrl() {
        return imageUrl;
    }
}
