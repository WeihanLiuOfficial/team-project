package entity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResearchAnnotationTest {
    @Test
    void preservesMultilineNotesAndNormalizesPhotoId() {
        String notes = "  Rock layers\nSecond observation.  ";
        ResearchAnnotation annotation = new ResearchAnnotation(" 260106 ", notes,
                Collections.emptyList());
        assertEquals("260106", annotation.getPhotoId());
        assertEquals(notes, annotation.getNotes());
    }

    @Test
    void allowsBookmarkWithoutNotesOrTags() {
        ResearchAnnotation annotation = new ResearchAnnotation("260106", "",
                Collections.emptyList());
        assertEquals("", annotation.getNotes());
        assertTrue(annotation.getTags().isEmpty());
    }

    @Test
    void stripsTagsDropsBlanksAndDeduplicatesInFirstOccurrenceOrder() {
        ResearchAnnotation annotation = new ResearchAnnotation("260106", "rocks",
                Arrays.asList(" geology ", "", " \t", "\u2003", "strata", "geology",
                        "Geology", "\u2003atmospheric\u2003"));
        assertEquals(Arrays.asList("geology", "strata", "Geology", "atmospheric"),
                new ArrayList<>(annotation.getTags()));
    }

    @Test
    void laterInputMutationsCannotChangeTags() {
        List<String> source = new ArrayList<>(Arrays.asList("geology", "strata"));
        ResearchAnnotation annotation = new ResearchAnnotation("260106", "rocks", source);
        source.clear();
        source.add("changed");
        assertEquals(Arrays.asList("geology", "strata"),
                new ArrayList<>(annotation.getTags()));
    }

    @Test
    void returnedTagsCannotBeModified() {
        ResearchAnnotation annotation = new ResearchAnnotation("260106", "rocks",
                Arrays.asList("geology", "strata"));
        assertThrows(UnsupportedOperationException.class,
                () -> annotation.getTags().add("changed"));
        assertThrows(UnsupportedOperationException.class,
                () -> annotation.getTags().remove("geology"));
        assertThrows(UnsupportedOperationException.class, () -> annotation.getTags().clear());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t\n", "\u2003"})
    void rejectsMissingPhotoId(String id) {
        assertThrows(IllegalArgumentException.class,
                () -> new ResearchAnnotation(id, "notes", Collections.emptyList()));
    }

    @Test
    void rejectsNullNotes() {
        assertThrows(IllegalArgumentException.class,
                () -> new ResearchAnnotation("260106", null, Collections.emptyList()));
    }

    @Test
    void rejectsNullTagCollection() {
        assertThrows(IllegalArgumentException.class,
                () -> new ResearchAnnotation("260106", "notes", null));
    }

    @Test
    void rejectsNullTagEntry() {
        assertThrows(IllegalArgumentException.class,
                () -> new ResearchAnnotation("260106", "notes", Arrays.asList("rocks", null)));
    }
}
