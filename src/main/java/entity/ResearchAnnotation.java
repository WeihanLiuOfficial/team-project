package entity;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/** Immutable research notes and tags associated with a photo's stable identifier. */
public final class ResearchAnnotation {
    private final String photoId;
    private final String notes;
    private final Set<String> tags;

    /**
     * Creates a journal entry. To edit an entry, construct a replacement value.
     *
     * @param photoId nonblank identifier linking this entry to its photograph
     * @param notes nonnull notes, retaining formatting; empty notes allow bookmarks
     * @param tags nonnull collection of nonnull tags; blanks are ignored after stripping
     * @throws IllegalArgumentException if the ID is blank or any required input is null
     */
    public ResearchAnnotation(String photoId, String notes, Collection<String> tags) {
        if (photoId == null || photoId.isBlank()) {
            throw new IllegalArgumentException("Photo ID must not be blank.");
        }
        if (notes == null) {
            throw new IllegalArgumentException("Notes must not be null; use empty text instead.");
        }
        if (tags == null) {
            throw new IllegalArgumentException("Tags must not be null; use an empty collection.");
        }
        Set<String> normalizedTags = new LinkedHashSet<>();
        for (String tag : tags) {
            if (tag == null) {
                throw new IllegalArgumentException("Tag entries must not be null.");
            }
            String normalized = tag.strip();
            if (!normalized.isEmpty()) {
                normalizedTags.add(normalized);
            }
        }
        this.photoId = photoId.strip();
        this.notes = notes;
        this.tags = Collections.unmodifiableSet(normalizedTags);
    }

    /**
     * Returns the stripped identifier of the associated photograph.
     *
     * @return the stripped identifier of the associated photograph
     */
    public String getPhotoId() {
        return photoId;
    }

    /**
     * Returns the original notes, including whitespace and line breaks.
     *
     * @return the original notes, including whitespace and line breaks
     */
    public String getNotes() {
        return notes;
    }

    /**
     * Returns an immutable set of case-sensitive tags in first-occurrence order.
     *
     * @return normalized tags, independent of the constructor's input collection
     */
    public Set<String> getTags() {
        return tags;
    }
}
