package use_case.mars_journal;

/** Loads the journal, including the valid empty-journal case. */
public final class LoadJournalInteractor implements LoadJournalInputBoundary {
    private final JournalDataAccess data;
    private final JournalOutputBoundary output;

    /** Connects journal persistence and the presenter for loading saved entries. */
    public LoadJournalInteractor(JournalDataAccess data, JournalOutputBoundary output) {
        this.data = data;
        this.output = output;
    }

    @Override
    public void execute() {
        try {
            output.journalLoaded(data.load());
        } catch (JournalException exception) {
            output.failed(exception.getMessage());
        }
    }
}
