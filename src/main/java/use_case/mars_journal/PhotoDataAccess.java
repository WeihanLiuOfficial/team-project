package use_case.mars_journal;

/** Boundary for retrieving a page of Curiosity photos. */
public interface PhotoDataAccess {
    PhotoPage search(int sol, String camera, int page) throws JournalException;
}
