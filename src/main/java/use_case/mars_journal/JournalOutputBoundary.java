package use_case.mars_journal;

import entity.JournalEntry;

import java.util.List;

/** Results delivered to a presenter, without a dependency on Swing. */
public interface JournalOutputBoundary {
    /** Presents a successful photo search and its zero-based page index. */
    void searchSucceeded(PhotoPage result, int page);

    /** Presents the entry after its annotation has been saved. */
    void annotationSaved(JournalEntry entry);

    /** Presents the saved entries loaded from the journal. */
    void journalLoaded(List<JournalEntry> entries);

    /** Presents a user-facing failure message. */
    void failed(String message);
}
