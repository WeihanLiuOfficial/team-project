package interface_adapter.mars_journal;

import entity.MissionObservation;
import use_case.mars_journal.JournalOutputBoundary;
import use_case.mars_journal.LoadJournalInputBoundary;
import use_case.mars_journal.SaveAnnotationInputBoundary;
import use_case.mars_journal.SearchPhotosInputBoundary;
import java.util.Arrays;

/** Converts UI text to use-case requests. Call operations on a background thread. */
public final class JournalController {
    private final SearchPhotosInputBoundary search;
    private final SaveAnnotationInputBoundary save;
    private final LoadJournalInputBoundary load;
    private final JournalOutputBoundary output;

    public JournalController(SearchPhotosInputBoundary search, SaveAnnotationInputBoundary save,
                             LoadJournalInputBoundary load, JournalOutputBoundary output) {
        this.search = search;
        this.save = save;
        this.load = load;
        this.output = output;
    }

    public void search(String sol, String camera, int page) {
        final int day;
        try { day = Integer.parseInt(sol == null ? "" : sol.strip()); }
        catch (NumberFormatException exception) {
            output.failed("Sol must be a non-negative whole number.");
            return;
        }
        search.execute(day, camera, page);
    }

    public void save(MissionObservation photo, String notes, String tags) {
        save.execute(photo, notes, tags == null ? null : Arrays.asList(tags.split(",", -1)));
    }

    public void loadJournal() { load.execute(); }
}
