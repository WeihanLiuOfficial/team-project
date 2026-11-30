package use_case.mars_journal;

import entity.MissionObservation;
import java.util.Collection;

/** Save or replace the annotation associated with a photograph. */
public interface SaveAnnotationInputBoundary {
    void execute(MissionObservation photo, String notes, Collection<String> tags);
}
