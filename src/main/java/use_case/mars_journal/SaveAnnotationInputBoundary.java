package use_case.mars_journal;

import entity.MissionObservation;

import java.util.Collection;

/** Save or replace the annotation associated with a photograph. */
public interface SaveAnnotationInputBoundary {
    /** Validates and saves notes and tags for the selected photo, reporting the result to the presenter. */
    void execute(MissionObservation photo, String notes, Collection<String> tags);
}
