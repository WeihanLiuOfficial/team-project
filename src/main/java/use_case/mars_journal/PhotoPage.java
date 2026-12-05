package use_case.mars_journal;

import entity.MissionObservation;
import java.util.List;

/** Immutable page of search results and continuation information. */
public final class PhotoPage {
    private final List<MissionObservation> photos;
    private final boolean more;

    public PhotoPage(List<MissionObservation> photos, boolean more) {
        this.photos = List.copyOf(photos);
        this.more = more;
    }

    public List<MissionObservation> getPhotos() { return photos; }
    public boolean hasMore() { return more; }
}
