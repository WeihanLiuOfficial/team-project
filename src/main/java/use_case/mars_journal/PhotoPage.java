package use_case.mars_journal;

import entity.MissionObservation;

import java.util.List;

/** Immutable page of search results and continuation information. */
public final class PhotoPage {
    private final List<MissionObservation> photos;
    private final boolean more;

    /** Creates a result page with a defensive copy of its photos and a continuation flag. */
    public PhotoPage(List<MissionObservation> photos, boolean more) {
        this.photos = List.copyOf(photos);
        this.more = more;
    }

    public List<MissionObservation> getPhotos() {
        return photos;
    }

    /** Returns whether the data source has another page of results. */
    public boolean hasMore() {
        return more;
    }
}
