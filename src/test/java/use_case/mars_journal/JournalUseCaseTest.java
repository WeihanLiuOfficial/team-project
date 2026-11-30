package use_case.mars_journal;

import entity.JournalEntry;
import entity.MissionObservation;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class JournalUseCaseTest {
    private static final MissionObservation PHOTO = new MissionObservation("a", 1, "MAST_LEFT",
            Instant.EPOCH, "https://example.com/a.jpg");
    private final RecordingOutput output = new RecordingOutput();

    @Test
    void invalidSearchNeverCallsExternalService() {
        SearchPhotosInteractor search = new SearchPhotosInteractor((s, c, p) -> {
            fail("Invalid input must not reach NASA"); return null;
        }, output);
        search.execute(-1, "MAST", 0);
        search.execute(1, "bad", 0);
        search.execute(1, null, 0);
        search.execute(1, "MAST", -1);
        assertEquals(4, output.errors);
    }

    @Test
    void searchPublishesPageAndHandlesNetworkFailure() {
        new SearchPhotosInteractor((s, c, p) -> new PhotoPage(List.of(PHOTO), true), output)
                .execute(1, "MAST", 2);
        assertEquals(2, output.page);
        assertTrue(output.photos.hasMore());
        new SearchPhotosInteractor((s, c, p) -> { throw new JournalException("offline"); }, output)
                .execute(1, "MAST", 0);
        assertEquals("offline", output.error);
    }

    @Test
    void savesNormalizedTagsOnlyAfterSuccessfulStorage() {
        MemoryJournal dao = new MemoryJournal();
        new SaveAnnotationInteractor(dao, output).execute(PHOTO, "notes",
                List.of(" rocks ", "rocks", ""));
        assertEquals(List.of("rocks"), List.copyOf(dao.entry.getAnnotation().getTags()));
        assertSame(dao.entry, output.saved);
    }

    @Test
    void invalidAnnotationAndWriteFailuresDoNotReportSuccess() {
        MemoryJournal dao = new MemoryJournal();
        SaveAnnotationInteractor save = new SaveAnnotationInteractor(dao, output);
        save.execute(null, "notes", List.of());
        save.execute(PHOTO, null, List.of());
        save.execute(PHOTO, "notes", null);
        assertEquals(3, output.errors);
        assertNull(dao.entry);
        dao.fail = true;
        save.execute(PHOTO, "notes", List.of());
        assertNull(output.saved);
        assertEquals("storage unavailable", output.error);
    }

    @Test
    void loadHandlesEmptyJournalAndReadFailures() {
        MemoryJournal dao = new MemoryJournal();
        LoadJournalInteractor load = new LoadJournalInteractor(dao, output);
        load.execute();
        assertEquals(List.of(), output.entries);
        dao.fail = true;
        load.execute();
        assertEquals("storage unavailable", output.error);
    }

    private static final class MemoryJournal implements JournalDataAccess {
        private JournalEntry entry;
        private boolean fail;
        public List<JournalEntry> load() throws JournalException {
            if (fail) { throw new JournalException("storage unavailable"); }
            return entry == null ? List.of() : List.of(entry);
        }
        public void save(JournalEntry next) throws JournalException {
            if (fail) { throw new JournalException("storage unavailable"); }
            entry = next;
        }
    }

    private static final class RecordingOutput implements JournalOutputBoundary {
        private int errors;
        private String error;
        private PhotoPage photos;
        private int page;
        private JournalEntry saved;
        private List<JournalEntry> entries;
        public void searchSucceeded(PhotoPage result, int resultPage) {
            photos = result; page = resultPage;
        }
        public void annotationSaved(JournalEntry entry) { saved = entry; }
        public void journalLoaded(List<JournalEntry> result) { entries = result; }
        public void failed(String message) { error = message; errors++; }
    }
}
