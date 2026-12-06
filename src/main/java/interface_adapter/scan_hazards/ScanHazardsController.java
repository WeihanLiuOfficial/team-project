package interface_adapter.scan_hazards;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import use_case.scan_hazards.ScanHazardsInputBoundary;
import use_case.scan_hazards.ScanHazardsInputData;
import use_case.scan_hazards.ScanHazardsOutputBoundary;

/**
 * Converts the text typed into the hazard monitor screen into a scan request.
 *
 * <p>Only reading the text happens here; the rules (date window, diameter range) are checked
 * by the use case. A blank field is passed on as a missing value.
 */
public final class ScanHazardsController {

    private final ScanHazardsInputBoundary useCase;
    private final ScanHazardsOutputBoundary outputBoundary;

    /**
     * Creates the controller.
     *
     * @param useCase the scan use case
     * @param outputBoundary receives input errors found before the use case runs
     */
    public ScanHazardsController(ScanHazardsInputBoundary useCase,
                                 ScanHazardsOutputBoundary outputBoundary) {
        this.useCase = Objects.requireNonNull(useCase);
        this.outputBoundary = Objects.requireNonNull(outputBoundary);
    }

    /**
     * Runs a scan with the values from the input fields. The caller must run this off the
     * Swing event dispatch thread, because the use case sends a network request.
     *
     * @param startText start date as YYYY-MM-DD
     * @param endText end date as YYYY-MM-DD
     * @param minDiameterText smallest diameter in metres, or blank for no limit
     * @param maxDiameterText largest diameter in metres, or blank for no limit
     */
    public void execute(String startText, String endText,
                        String minDiameterText, String maxDiameterText) {
        LocalDate startDate;
        LocalDate endDate;
        try {
            startDate = parseDate(startText);
            endDate = parseDate(endText);
        } catch (DateTimeParseException exception) {
            outputBoundary.prepareFailView("Dates must use the format YYYY-MM-DD.");
            return;
        }

        Double minDiameter;
        Double maxDiameter;
        try {
            minDiameter = parseDiameter(minDiameterText);
        } catch (NumberFormatException exception) {
            outputBoundary.prepareFailView("Minimum diameter must be a number.");
            return;
        }
        try {
            maxDiameter = parseDiameter(maxDiameterText);
        } catch (NumberFormatException exception) {
            outputBoundary.prepareFailView("Maximum diameter must be a number.");
            return;
        }

        useCase.execute(new ScanHazardsInputData(startDate, endDate, minDiameter, maxDiameter));
    }

    private static LocalDate parseDate(String text) {
        return isBlank(text) ? null : LocalDate.parse(text.strip());
    }

    private static Double parseDiameter(String text) {
        return isBlank(text) ? null : Double.valueOf(text.strip());
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
