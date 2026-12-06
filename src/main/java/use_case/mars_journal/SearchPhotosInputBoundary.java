package use_case.mars_journal;

/** Search request with a zero-based page number. */
public interface SearchPhotosInputBoundary {
    /** Validates the Sol, camera and page before searching and presenting the result. */
    void execute(int sol, String camera, int page);
}
