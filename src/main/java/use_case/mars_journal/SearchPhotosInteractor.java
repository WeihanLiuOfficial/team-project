package use_case.mars_journal;

import java.util.Set;

/** Validates user search choices before querying an external photo source. */
public final class SearchPhotosInteractor implements SearchPhotosInputBoundary {
    private static final Set<String> CAMERAS = Set.of("FHAZ", "RHAZ", "NAVCAM", "MAST");
    private final PhotoDataAccess data;
    private final JournalOutputBoundary output;

    /** Connects the photo data source and the presenter for validated searches. */
    public SearchPhotosInteractor(PhotoDataAccess data, JournalOutputBoundary output) {
        this.data = data;
        this.output = output;
    }

    @Override
    public void execute(int sol, String camera, int page) {
        if (sol < 0 || page < 0 || camera == null || !CAMERAS.contains(camera)) {
            output.failed("Enter a non-negative Sol and choose a supported camera.");
            return;
        }
        try {
            output.searchSucceeded(data.search(sol, camera, page), page);
        } catch (JournalException exception) {
            output.failed(exception.getMessage());
        }
    }
}
