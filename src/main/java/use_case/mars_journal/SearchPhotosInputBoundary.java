package use_case.mars_journal;

/** Search request with a zero-based page number. */
public interface SearchPhotosInputBoundary {
    void execute(int sol, String camera, int page);
}
