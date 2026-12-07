package use_case.mars_journal;

import entity.JournalEntry;

import java.util.List;

/** Boundary for persistent research entries. */
public interface JournalDataAccess {
    /** Loads saved entries, reporting unreadable or invalid journal data as a JournalException. */
    List<JournalEntry> load() throws JournalException;

    /** Saves an entry by photo ID while preserving other entries; reports persistence failures. */
    void save(JournalEntry entry) throws JournalException;
}
