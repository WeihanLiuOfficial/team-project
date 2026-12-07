package entity;

/** A saved photo and its annotation, linked by stable photo ID. */
public final class JournalEntry {
    private final MissionObservation photo;
    private final ResearchAnnotation annotation;

    /**
     * Creates an entry whose photo and annotation must refer to the same ID.
     *
     * @param photo photograph metadata
     * @param annotation research notes
     */
    public JournalEntry(MissionObservation photo, ResearchAnnotation annotation) {
        if (photo == null
                || annotation == null
                || !photo.getPhotoId().equals(annotation.getPhotoId())) {
            throw new IllegalArgumentException("Photo and annotation must have matching IDs.");
        }
        this.photo = photo;
        this.annotation = annotation;
    }

    /**
     * Returns the saved photograph metadata.
     *
     * @return saved photograph metadata
     */
    public MissionObservation getPhoto() {
        return photo;
    }

    /**
     * Returns the saved research annotation.
     *
     * @return saved annotation
     */
    public ResearchAnnotation getAnnotation() {
        return annotation;
    }
}
