package data_access;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import use_case.plan_session.SkyConditions;
import use_case.plan_session.WeatherGatewayException;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/**
 * Parses 7Timer! ASTRO JSON forecast payloads into validated {@link SkyConditions} snapshots.
 */
public final class SevenTimerAstroParser {

    private static final DateTimeFormatter INIT_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMddHH", Locale.ROOT);

    /**
     * Parses a 7Timer! ASTRO JSON string and selects the forecast slice closest to
     * {@code observationTime} (or the first slice when {@code init} or timestamp is absent).
     *
     * @param json raw JSON string returned by the 7Timer! ASTRO endpoint
     * @param observationTime target UTC observation timestamp (may be {@code null})
     * @return validated {@link SkyConditions} snapshot
     * @throws WeatherGatewayException if the response is empty, malformed, or contains invalid values
     */
    public SkyConditions parse(String json, Instant observationTime)
            throws WeatherGatewayException {
        if (json == null || json.isBlank()) {
            throw new WeatherGatewayException("Empty 7Timer! ASTRO response.");
        }

        try {
            JsonObject root = requireObject(JsonParser.parseString(json));
            JsonElement seriesElement = root.get("dataseries");
            if (seriesElement == null || !seriesElement.isJsonArray()) {
                throw new WeatherGatewayException("Missing or invalid dataseries array.");
            }
            JsonArray series = seriesElement.getAsJsonArray();
            if (series.isEmpty()) {
                throw new WeatherGatewayException("7Timer! ASTRO dataseries array is empty.");
            }

            Instant initInstant = parseInitInstant(root.get("init"));
            JsonObject chosenSlice = selectClosestSlice(series, initInstant, observationTime);

            int cloudCover = requireExactInt(chosenSlice, "cloudcover");
            int seeing = requireExactInt(chosenSlice, "seeing");
            int transparency = requireExactInt(chosenSlice, "transparency");
            return new SkyConditions(cloudCover, seeing, transparency);
        } catch (JsonParseException | IllegalStateException
                 | IllegalArgumentException | ArithmeticException exception) {
            throw new WeatherGatewayException(
                    "Malformed or invalid 7Timer! ASTRO forecast data.", exception);
        }
    }

    private static JsonObject selectClosestSlice(JsonArray series,
                                                 Instant initInstant,
                                                 Instant observationTime)
            throws WeatherGatewayException {
        if (initInstant == null || observationTime == null) {
            return requireObject(series.get(0));
        }

        JsonObject bestSlice = null;
        long bestDiffSeconds = Long.MAX_VALUE;
        for (JsonElement element : series) {
            JsonObject slice = requireObject(element);
            int timepointHours = requireExactInt(slice, "timepoint");
            Instant sliceTime = initInstant.plus(Duration.ofHours(timepointHours));
            long diffSeconds = Math.abs(Duration.between(sliceTime, observationTime).getSeconds());
            if (bestSlice == null || diffSeconds < bestDiffSeconds) {
                bestSlice = slice;
                bestDiffSeconds = diffSeconds;
            }
        }
        return bestSlice;
    }

    private static Instant parseInitInstant(JsonElement initElement) {
        if (initElement == null || !initElement.isJsonPrimitive()
                || !initElement.getAsJsonPrimitive().isString()) {
            return null;
        }
        try {
            LocalDateTime parsed = LocalDateTime.parse(
                    initElement.getAsString().trim(), INIT_FORMATTER);
            return parsed.toInstant(ZoneOffset.UTC);
        } catch (DateTimeParseException exception) {
            return null;
        }
    }

    private static JsonObject requireObject(JsonElement element)
            throws WeatherGatewayException {
        if (element == null || !element.isJsonObject()) {
            throw new WeatherGatewayException("Expected JSON object in 7Timer! response.");
        }
        return element.getAsJsonObject();
    }

    private static int requireExactInt(JsonObject object, String fieldName)
            throws WeatherGatewayException {
        JsonElement value = object.get(fieldName);
        if (value == null || !value.isJsonPrimitive()
                || !value.getAsJsonPrimitive().isNumber()) {
            throw new WeatherGatewayException("Missing or non-numeric field: " + fieldName);
        }
        BigDecimal number = value.getAsBigDecimal();
        return number.intValueExact();
    }
}
