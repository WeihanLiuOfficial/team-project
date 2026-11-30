package use_case.mars_journal;

import entity.JournalEntry;
import java.util.List;

/** Results delivered to a presenter, without a dependency on Swing. */
public interface JournalOutputBoundary {
    void searchSucceeded(PhotoPage result, int page);
    void annotationSaved(JournalEntry entry);
    void journalLoaded(List<JournalEntry> entries);
    void failed(String message);
}
