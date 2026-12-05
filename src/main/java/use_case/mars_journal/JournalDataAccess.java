package use_case.mars_journal;

import entity.JournalEntry;
import java.util.List;

/** Boundary for persistent research entries. */
public interface JournalDataAccess {
    List<JournalEntry> load() throws JournalException;
    void save(JournalEntry entry) throws JournalException;
}
