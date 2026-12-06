package use_case.mars_journal;

import entity.JournalEntry;
import entity.MissionObservation;
import entity.ResearchAnnotation;

import java.util.Collection;

/** Validates annotations and reports success only after persistence succeeds. */
public final class SaveAnnotationInteractor implements SaveAnnotationInputBoundary {
    private final JournalDataAccess data;
    private final JournalOutputBoundary output;

    /** Connects journal persistence and the presenter for annotation updates. */
    public SaveAnnotationInteractor(JournalDataAccess data, JournalOutputBoundary output) {
        this.data = data;
        this.output = output;
    }

    @Override
    public void execute(MissionObservation photo, String notes, Collection<String> tags) {
        if (photo == null) {
            output.failed("Select a photograph before saving.");
            return;
        }
        try {
            JournalEntry entry =
                    new JournalEntry(
                            photo, new ResearchAnnotation(photo.getPhotoId(), notes, tags));
            data.save(entry);
            output.annotationSaved(entry);
        } catch (IllegalArgumentException | JournalException exception) {
            output.failed(exception.getMessage());
        }
    }
}
