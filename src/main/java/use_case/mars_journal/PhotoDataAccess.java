package use_case.mars_journal;

/** Boundary for retrieving a page of Curiosity photos. */
public interface PhotoDataAccess {
    /** Retrieves a zero-based page for a Sol and camera, or throws JournalException on failure. */
    PhotoPage search(int sol, String camera, int page) throws JournalException;
}
