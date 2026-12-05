package data_access;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import entity.CelestialHazard;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import use_case.scan_hazards.HazardFeed;
import use_case.scan_hazards.HazardScanException;

/**
 * Converts a NASA NeoWs feed response into a {@link HazardFeed}.
 *
 * <p>A record with missing or malformed data is skipped and counted (UC1 extension 6a). This
 * includes a missing NASA hazard flag: guessing "not hazardous" could hide a dangerous
 * asteroid. A response whose overall structure is broken fails as a whole.
 */
public final class NeoWsFeedParser {

    /**
     * Parses the body of a {@code /feed} response.
     *
     * @param json the response body
     * @return the valid close approaches and the number of skipped records
     * @throws HazardScanException if the response is not a NeoWs feed
     */
    public HazardFeed parse(String json) throws HazardScanException {
        if (json == null || json.isBlank()) {
            throw brokenResponse("NASA returned an empty response.");
        }
        JsonElement root;
        try {
            root = JsonParser.parseString(json);
        }
        catch (JsonParseException exception) {
            throw brokenResponse("NASA returned a response that is not JSON.");
        }
        if (!root.isJsonObject() || !isObject(root.getAsJsonObject().get("near_earth_objects"))) {
            throw brokenResponse("NASA response has no near_earth_objects.");
        }

        List<CelestialHazard> hazards = new ArrayList<>();
        int skipped = 0;
        JsonObject days = root.getAsJsonObject().getAsJsonObject("near_earth_objects");
        for (Map.Entry<String, JsonElement> day : days.entrySet()) {
            if (!day.getValue().isJsonArray()) {
                throw brokenResponse("NASA response has no list for " + day.getKey() + ".");
            }
            for (JsonElement record : day.getValue().getAsJsonArray()) {
                try {
                    hazards.add(toHazard(record));
                }
                catch (IllegalArgumentException | DateTimeParseException exception) {
                    skipped++;
                }
            }
        }
        return new HazardFeed(hazards, skipped);
    }

    /**
     * Converts one NASA record.
     *
     * @throws IllegalArgumentException if a field is missing or invalid
     * @throws DateTimeParseException if the approach date is malformed
     */
    private static CelestialHazard toHazard(JsonElement record) {
        JsonObject asteroid = object(record, "record");
        JsonObject meters = object(object(asteroid.get("estimated_diameter"),
                "estimated_diameter").get("meters"), "meters");
        JsonObject approach = firstApproach(asteroid);

        return new CelestialHazard(
                text(asteroid, "id"),
                text(asteroid, "name"),
                LocalDate.parse(text(approach, "close_approach_date")),
                number(meters, "estimated_diameter_min"),
                number(meters, "estimated_diameter_max"),
                number(object(approach.get("relative_velocity"), "relative_velocity"),
                        "kilometers_per_second"),
                number(object(approach.get("miss_distance"), "miss_distance"), "lunar"),
                flag(asteroid, "is_potentially_hazardous_asteroid"));
    }

    private static JsonObject firstApproach(JsonObject asteroid) {
        JsonElement approaches = asteroid.get("close_approach_data");
        if (approaches == null || !approaches.isJsonArray()) {
            throw new IllegalArgumentException("Missing close_approach_data.");
        }
        JsonArray list = approaches.getAsJsonArray();
        if (list.isEmpty()) {
            throw new IllegalArgumentException("Empty close_approach_data.");
        }
        return object(list.get(0), "close_approach_data[0]");
    }

    private static JsonObject object(JsonElement element, String name) {
        if (!isObject(element)) {
            throw new IllegalArgumentException("Missing or invalid object: " + name);
        }
        return element.getAsJsonObject();
    }

    private static boolean isObject(JsonElement element) {
        return element != null && element.isJsonObject();
    }

    /** Reads a string or number field as text. */
    private static String text(JsonObject parent, String field) {
        JsonElement value = parent.get(field);
        if (value == null || !value.isJsonPrimitive()) {
            throw new IllegalArgumentException("Missing or invalid field: " + field);
        }
        return value.getAsString();
    }

    /** Reads a number; NASA sends some numbers as strings, e.g. "7.0382880003". */
    private static double number(JsonObject parent, String field) {
        return Double.parseDouble(text(parent, field));
    }

    private static boolean flag(JsonObject parent, String field) {
        JsonElement value = parent.get(field);
        if (value == null || !value.isJsonPrimitive()
                || !value.getAsJsonPrimitive().isBoolean()) {
            throw new IllegalArgumentException("Missing or invalid flag: " + field);
        }
        return value.getAsBoolean();
    }

    private static HazardScanException brokenResponse(String message) {
        return new HazardScanException(HazardScanException.Reason.UNREACHABLE, message);
    }
}
