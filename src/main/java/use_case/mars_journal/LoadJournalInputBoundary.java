package use_case.mars_journal;

/** Load persisted research entries. */
public interface LoadJournalInputBoundary {
    /** Loads the saved journal and reports either its entries or an error to the presenter. */
    void execute();
}
