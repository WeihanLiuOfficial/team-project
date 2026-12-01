package data_access;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import use_case.plan_session.SkyConditions;
import use_case.plan_session.WeatherGatewayException;

import java.time.Instant;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SevenTimerAstroParserTest {

    private static final String VALID_MULTI_SLICE_JSON =
            "{\"product\":\"astro\",\"init\":\"2026101500\",\"dataseries\":["
                    + "{\"timepoint\":3,\"cloudcover\":2,\"seeing\":3,\"transparency\":2},"
                    + "{\"timepoint\":6,\"cloudcover\":5,\"seeing\":4,\"transparency\":4},"
                    + "{\"timepoint\":9,\"cloudcover\":8,\"seeing\":7,\"transparency\":6}"
                    + "]}";

    private final SevenTimerAstroParser parser = new SevenTimerAstroParser();

    @Test
    void selectsForecastSliceClosestToObservationTime() throws WeatherGatewayException {
        SkyConditions nearThreeHours = parser.parse(
                VALID_MULTI_SLICE_JSON, Instant.parse("2026-10-15T02:00:00Z"));
        assertEquals(new SkyConditions(2, 3, 2), nearThreeHours);

        SkyConditions nearSixHours = parser.parse(
                VALID_MULTI_SLICE_JSON, Instant.parse("2026-10-15T05:30:00Z"));
        assertEquals(new SkyConditions(5, 4, 4), nearSixHours);

        SkyConditions nearNineHours = parser.parse(
                VALID_MULTI_SLICE_JSON, Instant.parse("2026-10-15T10:00:00Z"));
        assertEquals(new SkyConditions(8, 7, 6), nearNineHours);
    }

    @Test
    void fallsBackToFirstSliceWhenInitOrTimestampIsUnavailable() throws WeatherGatewayException {
        assertEquals(new SkyConditions(2, 3, 2), parser.parse(VALID_MULTI_SLICE_JSON, null));

        String missingInit = "{\"dataseries\":["
                + "{\"timepoint\":3,\"cloudcover\":1,\"seeing\":2,\"transparency\":1}"
                + "]}";
        assertEquals(new SkyConditions(1, 2, 1),
                parser.parse(missingInit, Instant.parse("2026-10-15T02:00:00Z")));

        String invalidInit = "{\"init\":\"not-a-date\",\"dataseries\":["
                + "{\"timepoint\":3,\"cloudcover\":4,\"seeing\":5,\"transparency\":3}"
                + "]}";
        assertEquals(new SkyConditions(4, 5, 3),
                parser.parse(invalidInit, Instant.parse("2026-10-15T02:00:00Z")));
    }

    @ParameterizedTest
    @MethodSource("invalidPayloads")
    void throwsWeatherGatewayExceptionOnMalformedPayload(String payload) {
        assertThrows(WeatherGatewayException.class,
                () -> parser.parse(payload, Instant.parse("2026-10-15T02:00:00Z")));
    }

    private static Stream<String> invalidPayloads() {
        return Stream.of(
                null,
                "",
                "   ",
                "<html>502 Bad Gateway</html>",
                "[]",
                "{}",
                "{\"dataseries\":[]}",
                "{\"dataseries\":\"bad\"}",
                "{\"dataseries\":[123]}",
                "{\"init\":\"2026101500\",\"dataseries\":["
                        + "{\"cloudcover\":1,\"seeing\":1,\"transparency\":1}]}",
                "{\"dataseries\":[{\"timepoint\":3,\"seeing\":1,\"transparency\":1}]}",
                "{\"dataseries\":[{\"timepoint\":3,\"cloudcover\":\"2\",\"seeing\":1,\"transparency\":1}]}",
                "{\"dataseries\":[{\"timepoint\":3,\"cloudcover\":2.5,\"seeing\":1,\"transparency\":1}]}",
                "{\"dataseries\":[{\"timepoint\":3,\"cloudcover\":10,\"seeing\":1,\"transparency\":1}]}",
                "{\"dataseries\":[{\"timepoint\":3,\"cloudcover\":1,\"seeing\":0,\"transparency\":1}]}",
                "{\"dataseries\":[{\"timepoint\":3,\"cloudcover\":1,\"seeing\":1,\"transparency\":9}]}"
        );
    }
}
