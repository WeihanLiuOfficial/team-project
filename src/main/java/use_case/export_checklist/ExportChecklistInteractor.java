package use_case.export_checklist;

import entity.ObservationSession;
import entity.ObservationTarget;
import entity.TargetEvaluation;
import entity.TelescopeEquipment;

import java.util.Locale;
import java.util.Objects;

/**
 * Use case interactor that formats an {@link ObservationSession} into a standalone CSV
 * or Markdown observing checklist and writes it through {@link ChecklistFileWriterInterface}.
 */
public final class ExportChecklistInteractor implements ExportChecklistInputBoundary {

    private static final String CSV_HEADER =
            "target_id,name,object_type,altitude_deg,apparent_magnitude,"
                    + "angular_size_arcsec,status,fits_fov,viewing_score";
    private static final String NOT_AVAILABLE = "N/A";
    private static final String LINE_BREAK = "\n";

    private final ChecklistFileWriterInterface fileWriter;
    private final ExportChecklistOutputBoundary presenter;

    /**
     * Constructs an {@code ExportChecklistInteractor} with injected writer and output ports.
     *
     * @param fileWriter non-null checklist file writer port
     * @param presenter non-null checklist export output boundary
     */
    public ExportChecklistInteractor(ChecklistFileWriterInterface fileWriter,
                                     ExportChecklistOutputBoundary presenter) {
        this.fileWriter = Objects.requireNonNull(fileWriter, "Checklist file writer is required.");
        this.presenter = Objects.requireNonNull(presenter, "Checklist presenter is required.");
    }

    @Override
    public void execute(ExportChecklistInputData inputData) {
        String validationError = validateInput(inputData);
        if (validationError != null) {
            presenter.prepareFailView(validationError);
            return;
        }

        ObservationSession session = inputData.getSession();
        ChecklistFormat format = inputData.getFormat();
        String destinationPath = inputData.getDestinationPath().trim();

        String content = format == ChecklistFormat.CSV
                ? formatCsv(session)
                : formatMarkdown(session);

        try {
            fileWriter.writeText(destinationPath, content);
            presenter.prepareSuccessView(new ExportChecklistOutputData(
                    destinationPath,
                    format,
                    "Exported " + format.getDisplayName() + " checklist to " + destinationPath));
        } catch (ChecklistExportException exception) {
            presenter.prepareFailView("Could not export checklist to the selected location.");
        }
    }

    private static String validateInput(ExportChecklistInputData inputData) {
        if (inputData == null || inputData.getSession() == null) {
            return "Generate or load an observation plan before exporting.";
        }
        if (inputData.getSession().getPlannedTargets().isEmpty()) {
            return "Cannot export an empty observation checklist.";
        }
        if (inputData.getFormat() == null) {
            return "Please choose a checklist export format.";
        }
        if (inputData.getDestinationPath() == null
                || inputData.getDestinationPath().trim().isEmpty()) {
            return "Please choose a destination file path.";
        }
        return null;
    }

    private static String formatCsv(ObservationSession session) {
        StringBuilder builder = new StringBuilder();
        builder.append(CSV_HEADER).append(LINE_BREAK);
        for (ObservationTarget target : session.getPlannedTargets()) {
            String altitudeText = NOT_AVAILABLE;
            String statusText = NOT_AVAILABLE;
            String fitsText = NOT_AVAILABLE;
            String scoreText = NOT_AVAILABLE;

            if (target.getEvaluation().isPresent()) {
                TargetEvaluation eval = target.getEvaluation().get();
                altitudeText = String.format(Locale.ROOT, "%.2f", eval.getAltitudeDeg());
                statusText = eval.getVisibilityStatus().getDisplayLabel();
                fitsText = eval.isFitsInFov() ? "Yes" : "No";
                scoreText = String.format(Locale.ROOT, "%.2f", eval.getViewingScore());
            }

            builder.append(escapeCsv(target.getTargetId())).append(',')
                    .append(escapeCsv(target.getName())).append(',')
                    .append(escapeCsv(target.getObjectType())).append(',')
                    .append(altitudeText).append(',')
                    .append(String.format(Locale.ROOT, "%.2f", target.getApparentMagnitude()))
                    .append(',')
                    .append(String.format(Locale.ROOT, "%.1f", target.getAngularSizeArcsec()))
                    .append(',')
                    .append(escapeCsv(statusText)).append(',')
                    .append(fitsText).append(',')
                    .append(scoreText)
                    .append(LINE_BREAK);
        }
        return builder.toString();
    }

    private static String formatMarkdown(ObservationSession session) {
        TelescopeEquipment equipment = session.getEquipment();
        StringBuilder builder = new StringBuilder();
        builder.append("# Observation Session Checklist").append(LINE_BREAK).append(LINE_BREAK);
        builder.append("- **Session ID:** `").append(session.getSessionId())
                .append('`').append(LINE_BREAK);
        builder.append("- **UTC Time:** ").append(session.getObservationTime())
                .append(LINE_BREAK);
        builder.append(String.format(
                Locale.ROOT, "- **Observer Location:** %.4f, %.4f",
                session.getObserverLatitude(), session.getObserverLongitude()))
                .append(LINE_BREAK);
        builder.append(String.format(
                Locale.ROOT,
                "- **Equipment:** %s (Aperture %.0f mm, Rayleigh %.2f\", "
                        + "Limiting Mag %.2f, %.1fx, TFOV %.2f deg)",
                equipment.getName(),
                equipment.getApertureMm(),
                equipment.getRayleighLimitArcsec(),
                equipment.getLimitingMagnitude(),
                equipment.getMagnification(),
                equipment.getTrueFieldOfViewDeg())).append(LINE_BREAK);
        builder.append("- **Sky Conditions:** ").append(session.getWeatherSummary())
                .append(LINE_BREAK).append(LINE_BREAK);

        builder.append("| Done | Target | Name | Type | Alt (deg) | Mag | Status | FOV | Score |")
                .append(LINE_BREAK);
        builder.append("|------|--------|------|------|-----------|-----|--------|-----|-------|")
                .append(LINE_BREAK);

        for (ObservationTarget target : session.getPlannedTargets()) {
            String altitudeText = NOT_AVAILABLE;
            String statusText = NOT_AVAILABLE;
            String fitsText = NOT_AVAILABLE;
            String scoreText = NOT_AVAILABLE;

            if (target.getEvaluation().isPresent()) {
                TargetEvaluation eval = target.getEvaluation().get();
                altitudeText = String.format(Locale.ROOT, "%.2f", eval.getAltitudeDeg());
                statusText = eval.getVisibilityStatus().getDisplayLabel();
                fitsText = eval.isFitsInFov() ? "Yes" : "No";
                scoreText = String.format(Locale.ROOT, "%.2f", eval.getViewingScore());
            }

            builder.append(String.format(
                    Locale.ROOT,
                    "| [ ] | %s | %s | %s | %s | %.2f | %s | %s | %s |",
                    target.getTargetId(),
                    target.getName(),
                    target.getObjectType(),
                    altitudeText,
                    target.getApparentMagnitude(),
                    statusText,
                    fitsText,
                    scoreText)).append(LINE_BREAK);
        }
        return builder.toString();
    }

    private static String escapeCsv(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
