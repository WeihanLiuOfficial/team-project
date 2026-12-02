package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.CelestialHazard;
import java.time.LocalDate;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import use_case.scan_hazards.HazardFeed;
import use_case.scan_hazards.HazardScanException;

class NeoWsFeedParserTest {

    private static final String ID = "\"2499582\"";
    private static final String NAME = "\"499582 (2010 TH19)\"";
    private static final String DATE = "\"2026-12-02\"";
    private static final String MIN_D = "208.2355990473";
    private static final String MAX_D = "465.6289548051";
    private static final String VELOCITY = "\"7.0382880003\"";
    private static final String LUNAR = "\"33.8144458051\"";

    private final NeoWsFeedParser parser = new NeoWsFeedParser();

    // ---- Valid responses ----

    @Test
    void parsesRecordInNasaFormat() throws HazardScanException {
        HazardFeed feed = parser.parse(feed(validRecord()));

        assertEquals(1, feed.getHazards().size());
        assertEquals(0, feed.getSkippedRecords());
        CelestialHazard hazard = feed.getHazards().get(0);
        assertEquals("2499582", hazard.getId());
        assertEquals("499582 (2010 TH19)", hazard.getName());
        assertEquals(LocalDate.of(2026, 12, 2), hazard.getApproachDate());
        assertEquals((208.2355990473 + 465.6289548051) / 2, hazard.getDiameterMeters(), 1e-9);
        assertEquals(7.0382880003, hazard.getVelocityKmPerSecond(), 1e-9);
        assertEquals(33.8144458051, hazard.getMissDistanceLunar(), 1e-9);
        assertTrue(hazard.isPotentiallyHazardous());
    }

    @Test
    void collectsRecordsFromEveryDay() throws HazardScanException {
        String json = "{\"element_count\":3,\"near_earth_objects\":{"
                + "\"2026-12-02\":[" + validRecord() + "," + validRecord() + "],"
                + "\"2026-12-01\":[" + validRecord() + "]}}";

        HazardFeed feed = parser.parse(json);

        assertEquals(3, feed.getHazards().size());
        assertEquals(0, feed.getSkippedRecords());
    }

    @Test
    void emptyWindowGivesEmptyFeed() throws HazardScanException {
        HazardFeed feed = parser.parse("{\"element_count\":0,\"near_earth_objects\":{}}");

        assertTrue(feed.getHazards().isEmpty());
        assertEquals(0, feed.getSkippedRecords());
    }

    @Test
    void acceptsNumbersWrittenWithoutQuotes() throws HazardScanException {
        String record = record(ID, NAME, "false", MIN_D, MAX_D, DATE, "7.5", "20");

        CelestialHazard hazard = parser.parse(feed(record)).getHazards().get(0);

        assertEquals(7.5, hazard.getVelocityKmPerSecond());
        assertEquals(20.0, hazard.getMissDistanceLunar());
    }

    // ---- Broken records are skipped and counted (UC1 extension 6a) ----

    @ParameterizedTest(name = "{0}")
    @MethodSource("brokenRecords")
    void skipsAndCountsBrokenRecord(String label, String brokenRecord)
            throws HazardScanException {
        HazardFeed feed = parser.parse(feed(validRecord() + "," + brokenRecord));

        assertEquals(1, feed.getHazards().size());
        assertEquals(1, feed.getSkippedRecords());
    }

    static Stream<Arguments> brokenRecords() {
        return Stream.of(
                Arguments.of("record is not an object", "\"oops\""),
                Arguments.of("record is null", "null"),
                Arguments.of("max diameter below min", record(ID, NAME, "true", MAX_D, MIN_D,
                        DATE, VELOCITY, LUNAR)),
                Arguments.of("negative velocity", record(ID, NAME, "true", MIN_D, MAX_D, DATE,
                        "\"-7.0\"", LUNAR)),
                Arguments.of("missing id", record(null, NAME, "true", MIN_D, MAX_D, DATE,
                        VELOCITY, LUNAR)),
                Arguments.of("null name", record(ID, "null", "true", MIN_D, MAX_D, DATE,
                        VELOCITY, LUNAR)),
                Arguments.of("blank name", record(ID, "\" \"", "true", MIN_D, MAX_D, DATE,
                        VELOCITY, LUNAR)),
                Arguments.of("hazard flag is text", record(ID, NAME, "\"yes\"", MIN_D, MAX_D,
                        DATE, VELOCITY, LUNAR)),
                Arguments.of("missing hazard flag", record(ID, NAME, null, MIN_D, MAX_D, DATE,
                        VELOCITY, LUNAR)),
                Arguments.of("hazard flag is an object", record(ID, NAME, "{}", MIN_D, MAX_D,
                        DATE, VELOCITY, LUNAR)),
                Arguments.of("missing diameter", record(ID, NAME, "true", null, MAX_D, DATE,
                        VELOCITY, LUNAR)),
                Arguments.of("zero diameter", record(ID, NAME, "true", "0", "0", DATE,
                        VELOCITY, LUNAR)),
                Arguments.of("malformed velocity", record(ID, NAME, "true", MIN_D, MAX_D, DATE,
                        "\"fast\"", LUNAR)),
                Arguments.of("velocity is an object", record(ID, NAME, "true", MIN_D, MAX_D,
                        DATE, "{}", LUNAR)),
                Arguments.of("NaN miss distance", record(ID, NAME, "true", MIN_D, MAX_D, DATE,
                        VELOCITY, "\"NaN\"")),
                Arguments.of("missing miss distance", record(ID, NAME, "true", MIN_D, MAX_D,
                        DATE, VELOCITY, null)),
                Arguments.of("malformed date", record(ID, NAME, "true", MIN_D, MAX_D,
                        "\"2026-Dec-02\"", VELOCITY, LUNAR)),
                Arguments.of("no close approach", recordWithApproaches("[]")),
                Arguments.of("close approach not a list", recordWithApproaches("{}")),
                Arguments.of("close approach not an object", recordWithApproaches("[1]")),
                Arguments.of("close approach missing", "{\"id\":" + ID + ",\"name\":" + NAME
                        + ",\"is_potentially_hazardous_asteroid\":true,"
                        + "\"estimated_diameter\":{\"meters\":{\"estimated_diameter_min\":1,"
                        + "\"estimated_diameter_max\":2}}}"),
                Arguments.of("diameter group missing", "{\"id\":" + ID + ",\"name\":" + NAME
                        + ",\"is_potentially_hazardous_asteroid\":true,"
                        + "\"close_approach_data\":[" + approach(DATE, VELOCITY, LUNAR) + "]}"));
    }

    // ---- Broken responses are a failure of the whole request ----

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        "   ",
        "<html>Service unavailable</html>",
        "[]",
        "{\"element_count\":0}",
        "{\"near_earth_objects\":[]}",
        "{\"near_earth_objects\":{\"2026-12-02\":{}}}",
        "{\"near_earth_objects\":{\"2026-12-02\":["
    })
    void brokenResponseThrowsUnreachable(String json) {
        HazardScanException exception =
                assertThrows(HazardScanException.class, () -> parser.parse(json));

        assertEquals(HazardScanException.Reason.UNREACHABLE, exception.getReason());
    }

    // ---- Helpers ----

    private static String feed(String records) {
        return "{\"element_count\":1,\"near_earth_objects\":{\"2026-12-02\":[" + records + "]}}";
    }

    private static String validRecord() {
        return record(ID, NAME, "true", MIN_D, MAX_D, DATE, VELOCITY, LUNAR);
    }

    /** Builds one NASA record from raw JSON values; a null value leaves the field out. */
    private static String record(String id, String name, String hazardous, String minDiameter,
                                 String maxDiameter, String date, String velocity,
                                 String lunar) {
        return "{" + field("id", id) + field("name", name)
                + field("is_potentially_hazardous_asteroid", hazardous)
                + "\"estimated_diameter\":{\"meters\":{"
                + field("estimated_diameter_min", minDiameter)
                + field("estimated_diameter_max", maxDiameter)
                + "\"unit\":\"m\"}},"
                + "\"close_approach_data\":[" + approach(date, velocity, lunar) + "]}";
    }

    private static String recordWithApproaches(String approaches) {
        return "{\"id\":" + ID + ",\"name\":" + NAME
                + ",\"is_potentially_hazardous_asteroid\":true,"
                + "\"estimated_diameter\":{\"meters\":{\"estimated_diameter_min\":" + MIN_D
                + ",\"estimated_diameter_max\":" + MAX_D + "}},"
                + "\"close_approach_data\":" + approaches + "}";
    }

    private static String approach(String date, String velocity, String lunar) {
        return "{" + field("close_approach_date", date)
                + "\"relative_velocity\":{" + field("kilometers_per_second", velocity)
                + "\"unit\":\"km/s\"},"
                + "\"miss_distance\":{" + field("lunar", lunar) + "\"unit\":\"LD\"}}";
    }

    private static String field(String name, String rawValue) {
        return rawValue == null ? "" : "\"" + name + "\":" + rawValue + ",";
    }
}
