package interface_adapter.mars_journal;

import entity.JournalEntry;
import entity.MissionObservation;
import entity.ResearchAnnotation;
import org.junit.jupiter.api.Test;
import use_case.mars_journal.PhotoPage;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class JournalAdaptersTest {
    private final JournalViewModel model = new JournalViewModel();
    private final JournalPresenter presenter = new JournalPresenter(model);
    private final MissionObservation photo = new MissionObservation("a", 1, "MAST_LEFT",
            Instant.EPOCH, "https://example.com/a.jpg");

    @Test
    void controllerRejectsNonnumericSolAndSplitsTags() {
        AtomicInteger searches = new AtomicInteger();
        JournalController controller = new JournalController((s, c, p) -> {
            assertEquals(1000, s); searches.incrementAndGet();
        }, (p, notes, tags) -> assertEquals(List.of(" rock", "layers "), List.copyOf(tags)),
                () -> { }, presenter);
        controller.search("not a number", "MAST", 0);
        assertTrue(model.getState().isError());
        assertEquals(0, searches.get());
        controller.search(" 1000 ", "MAST", 0);
        assertEquals(1, searches.get());
        controller.save(photo, "notes", " rock,layers ");
    }

    @Test
    void savesPreserveSearchResultsAndErrorsPreserveSavedNotes() {
        presenter.searchSucceeded(new PhotoPage(List.of(photo), true), 1);
        presenter.annotationSaved(new JournalEntry(photo,
                new ResearchAnnotation("a", "saved", List.of("rock"))));
        assertEquals(1, model.getState().getPhotos().size());
        assertEquals("saved", model.getState().getEntries().get("a").getAnnotation().getNotes());
        presenter.failed("cannot save");
        assertTrue(model.getState().isError());
        assertEquals("saved", model.getState().getEntries().get("a").getAnnotation().getNotes());
        assertThrows(UnsupportedOperationException.class,
                () -> model.getState().getEntries().clear());
    }

    @Test
    void loadedJournalExposesPhotosAndDisablesPagination() {
        presenter.journalLoaded(List.of(new JournalEntry(photo,
                new ResearchAnnotation("a", "saved", List.of()))));
        assertEquals("a", model.getState().getPhotos().get(0).getPhotoId());
        assertTrue(model.getState().isJournal());
        assertFalse(model.getState().hasMore());
        assertFalse(model.getState().isError());
        presenter.searchSucceeded(new PhotoPage(List.of(), false), 0);
        assertFalse(model.getState().isJournal());
        assertTrue(model.getState().getPhotos().isEmpty());
    }
}
