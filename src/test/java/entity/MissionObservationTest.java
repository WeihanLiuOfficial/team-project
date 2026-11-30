package entity;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MissionObservationTest {
    private static final Instant TAKEN = Instant.parse("2015-05-30T19:07:43Z");
    private static final String URL = "https://mars.nasa.gov/photo.jpg";

    @Test
    void normalizesIdentifiersAndAcceptsSolZero() {
        MissionObservation photo = new MissionObservation(" 260106 ", 0,
                " MAST_RIGHT ", TAKEN, " " + URL + " ");
        assertEquals("260106", photo.getPhotoId());
        assertEquals(0, photo.getSol());
        assertEquals("MAST_RIGHT", photo.getCamera());
        assertEquals(TAKEN, photo.getDateTaken());
        assertEquals(URL, photo.getImageUrl());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t\n", "\u2003"})
    void rejectsMissingPhotoId(String id) {
        assertThrows(IllegalArgumentException.class,
                () -> new MissionObservation(id, 1000, "MAST_RIGHT", TAKEN, URL));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t\n", "\u2003"})
    void rejectsMissingCamera(String camera) {
        assertThrows(IllegalArgumentException.class,
                () -> new MissionObservation("260106", 1000, camera, TAKEN, URL));
    }

    @Test
    void rejectsNegativeSol() {
        assertThrows(IllegalArgumentException.class,
                () -> new MissionObservation("260106", -1, "MAST_RIGHT", TAKEN, URL));
    }

    @Test
    void rejectsMissingDate() {
        assertThrows(IllegalArgumentException.class,
                () -> new MissionObservation("260106", 1000, "MAST_RIGHT", null, URL));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "photo.jpg", "https:///photo.jpg", "ftp://example.com/a",
            "https://example.com/bad path", "https://", "not a url"})
    void rejectsMissingOrUnusableImageAddress(String url) {
        assertThrows(IllegalArgumentException.class,
                () -> new MissionObservation("260106", 1000, "MAST_RIGHT", TAKEN, url));
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://example.com/a.jpg", "https://example.com/a.jpg?q=1",
            "HTTPS://example.com/a.jpg"})
    void preservesValidHttpAddressesWithoutRewriting(String url) {
        MissionObservation photo = new MissionObservation("260106", 1000,
                "MAST_RIGHT", TAKEN, url);
        assertEquals(url, photo.getImageUrl());
    }
}
