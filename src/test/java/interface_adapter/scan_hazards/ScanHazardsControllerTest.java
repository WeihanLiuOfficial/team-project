package interface_adapter.scan_hazards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import use_case.scan_hazards.ScanHazardsInputData;
import use_case.scan_hazards.ScanHazardsOutputBoundary;
import use_case.scan_hazards.ScanHazardsOutputData;

class ScanHazardsControllerTest {

    private final List<ScanHazardsInputData> inputs = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();
    private final ScanHazardsController controller =
            new ScanHazardsController(inputs::add, new RecordingOutput());

    @Test
    void convertsTextToInputData() {
        controller.execute(" 2026-12-01 ", "2026-12-07", " 50 ", "1000.5");

        assertEquals(1, inputs.size());
        ScanHazardsInputData input = inputs.get(0);
        assertEquals(LocalDate.of(2026, 12, 1), input.getStartDate());
        assertEquals(LocalDate.of(2026, 12, 7), input.getEndDate());
        assertEquals(50.0, input.getMinDiameterMeters());
        assertEquals(1000.5, input.getMaxDiameterMeters());
        assertEquals(List.of(), errors);
    }

    @Test
    void blankFieldsBecomeMissingValues() {
        controller.execute("", null, "  ", null);

        ScanHazardsInputData input = inputs.get(0);
        assertNull(input.getStartDate());
        assertNull(input.getEndDate());
        assertNull(input.getMinDiameterMeters());
        assertNull(input.getMaxDiameterMeters());
    }

    @ParameterizedTest
    @CsvSource({
        "2026/12/01, 2026-12-07, '',  '',  Dates must use the format YYYY-MM-DD.",
        "2026-12-01, tomorrow,   '',  '',  Dates must use the format YYYY-MM-DD.",
        "2026-02-30, 2026-03-02, '',  '',  Dates must use the format YYYY-MM-DD.",
        "2026-12-01, 2026-12-07, big, '',  Minimum diameter must be a number.",
        "2026-12-01, 2026-12-07, '',  1km, Maximum diameter must be a number."
    })
    void unreadableTextIsReportedWithoutRunningUseCase(String start, String end, String min,
                                                       String max, String expectedError) {
        controller.execute(start, end, min, max);

        assertEquals(List.of(), inputs);
        assertEquals(List.of(expectedError), errors);
    }

    @Test
    void rejectsMissingCollaborators() {
        RecordingOutput output = new RecordingOutput();

        assertThrows(NullPointerException.class, () -> new ScanHazardsController(null, output));
        assertThrows(NullPointerException.class,
                () -> new ScanHazardsController(inputs::add, null));
    }

    private final class RecordingOutput implements ScanHazardsOutputBoundary {
        @Override
        public void prepareSuccessView(ScanHazardsOutputData outputData) {
            throw new AssertionError("The controller never reports success.");
        }

        @Override
        public void prepareFailView(String errorMessage) {
            errors.add(errorMessage);
        }
    }
}
