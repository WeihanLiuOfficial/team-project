package interface_adapter.mars_journal;

import entity.JournalEntry;
import entity.MissionObservation;

import use_case.mars_journal.JournalOutputBoundary;
import use_case.mars_journal.PhotoPage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Turns use-case outcomes into complete display snapshots. */
public final class JournalPresenter implements JournalOutputBoundary {
    private final JournalViewModel model;

    /** Creates a presenter that publishes use-case results to the supplied view model. */
    public JournalPresenter(JournalViewModel model) {
        this.model = model;
    }

    @Override
    public void searchSucceeded(PhotoPage result, int page) {
        String message =
                result.getPhotos().isEmpty()
                        ? "No photos match this search."
                        : "Page " + (page + 1) + " - " + result.getPhotos().size() + " photos";
        model.update(
                new JournalViewModel.State(
                        result.getPhotos(),
                        model.getState().getEntries(),
                        page,
                        result.hasMore(),
                        false,
                        message,
                        JournalViewModel.Kind.SEARCH));
    }

    @Override
    public void annotationSaved(JournalEntry entry) {
        JournalViewModel.State old = model.getState();
        Map<String, JournalEntry> entries = new LinkedHashMap<>(old.getEntries());
        entries.put(entry.getPhoto().getPhotoId(), entry);
        model.update(
                new JournalViewModel.State(
                        old.getPhotos(),
                        entries,
                        old.getPage(),
                        old.hasMore(),
                        old.isJournal(),
                        "Saved photo " + entry.getPhoto().getPhotoId() + " to your journal.",
                        JournalViewModel.Kind.SAVED));
    }

    @Override
    public void journalLoaded(List<JournalEntry> entries) {
        Map<String, JournalEntry> indexed = new LinkedHashMap<>();
        List<MissionObservation> photos = new ArrayList<>();
        for (JournalEntry entry : entries) {
            indexed.put(entry.getPhoto().getPhotoId(), entry);
            photos.add(entry.getPhoto());
        }
        model.update(
                new JournalViewModel.State(
                        photos,
                        indexed,
                        0,
                        false,
                        true,
                        "Research journal - " + entries.size() + " saved photos",
                        JournalViewModel.Kind.LOADED));
    }

    @Override
    public void failed(String message) {
        JournalViewModel.State old = model.getState();
        model.update(
                new JournalViewModel.State(
                        old.getPhotos(),
                        old.getEntries(),
                        old.getPage(),
                        old.hasMore(),
                        old.isJournal(),
                        message,
                        JournalViewModel.Kind.ERROR));
    }
}
