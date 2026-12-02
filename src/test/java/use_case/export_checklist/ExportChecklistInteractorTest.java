package use_case.export_checklist;

import entity.ObservationSession;
import entity.ObservationTarget;
import entity.TargetEvaluation;
import entity.TelescopeEquipment;
import entity.VisibilityStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExportChecklistInteractorTest {

    private static final TelescopeEquipment SCOPE =
            new TelescopeEquipment("eq-200", "200mm Dobsonian", 200.0, 1200.0, 25.0);

    private static final ObservationTarget M31_EVALUATED = new ObservationTarget(
            "M31", "Andromeda, \"Great\" Galaxy", "Galaxy", 0.7122, 41.27, 3.44, 10680.0)
            .withEvaluation(new TargetEvaluation(63.23, VisibilityStatus.RESOLVABLE, false, 78.10));

    private static final ObservationTarget M57_EVALUATED = new ObservationTarget(
            "M57", "Ring Nebula", "Planetary Nebula", 18.8931, 33.03, 8.80, 86.0)
            .withEvaluation(new TargetEvaluation(49.40, VisibilityStatus.RESOLVABLE, true, 77.49));

    private static final ObservationTarget UNEVALUATED_TARGET = new ObservationTarget(
            "M13", "Hercules\nCluster", "Globular Cluster", 16.6947, 36.46, 5.80, 1200.0);

    private static final ObservationSession SAMPLE_SESSION = new ObservationSession(
            "sess-1",
            Instant.parse("2026-10-15T02:00:00Z"),
            43.65,
            -79.38,
            SCOPE,
            "Clear skies (cloud 1/9, seeing 1/8, transparency 1/8)",
            false,
            List.of(M31_EVALUATED, M57_EVALUATED, UNEVALUATED_TARGET));

    @Test
    void exportsEscapedCsvChecklistWithEvaluatedAndUnevaluatedTargets() {
        RecordingWriter writer = new RecordingWriter();
        RecordingPresenter presenter = new RecordingPresenter();
        ExportChecklistInteractor interactor = new ExportChecklistInteractor(writer, presenter);

        interactor.execute(new ExportChecklistInputData(
                SAMPLE_SESSION, ChecklistFormat.CSV, "  plan.csv  "));

        assertNull(presenter.errorMessage);
        assertNotNull(presenter.outputData);
        assertEquals("plan.csv", presenter.outputData.getExportedPath());
        assertEquals(ChecklistFormat.CSV, presenter.outputData.getFormat());
        assertEquals(".csv", ChecklistFormat.CSV.getFileExtension());
        assertTrue(presenter.outputData.getMessage().contains("CSV"));

        assertEquals("plan.csv", writer.writtenPath);
        assertTrue(writer.writtenContent.startsWith("target_id,name,object_type,"));
        assertTrue(writer.writtenContent.contains("\"Andromeda, \"\"Great\"\" Galaxy\""));
        assertTrue(writer.writtenContent.contains(
                "M57,Ring Nebula,Planetary Nebula,49.40,8.80,86.0,Resolvable,Yes,77.49"));
        assertTrue(writer.writtenContent.contains("\"Hercules\nCluster\""));
        assertTrue(writer.writtenContent.contains(",N/A,N/A,N/A"));
    }

    @Test
    void exportsMarkdownChecklistWithOpticalAndWeatherHeader() {
        RecordingWriter writer = new RecordingWriter();
        RecordingPresenter presenter = new RecordingPresenter();
        ExportChecklistInteractor interactor = new ExportChecklistInteractor(writer, presenter);

        interactor.execute(new ExportChecklistInputData(
                SAMPLE_SESSION, ChecklistFormat.MARKDOWN, "checklist.md"));

        assertNull(presenter.errorMessage);
        assertEquals(ChecklistFormat.MARKDOWN, presenter.outputData.getFormat());
        assertEquals(".md", ChecklistFormat.MARKDOWN.getFileExtension());
        assertTrue(writer.writtenContent.contains("# Observation Session Checklist"));
        assertTrue(writer.writtenContent.contains("200mm Dobsonian"));
        assertTrue(writer.writtenContent.contains("Clear skies"));
        assertTrue(writer.writtenContent.contains("| [ ] | M31 |"));
        assertTrue(writer.writtenContent.contains(
                "| [ ] | M57 | Ring Nebula | Planetary Nebula | 49.40 | 8.80 "
                        + "| Resolvable | Yes | 77.49 |"));
        assertTrue(writer.writtenContent.contains("| N/A | 5.80 | N/A | N/A | N/A |"));
    }

    @Test
    void rejectsInvalidInputsWithoutWriting() {
        RecordingWriter writer = new RecordingWriter();
        RecordingPresenter presenter = new RecordingPresenter();
        ExportChecklistInteractor interactor = new ExportChecklistInteractor(writer, presenter);

        interactor.execute(null);
        assertNotNull(presenter.errorMessage);

        interactor.execute(new ExportChecklistInputData(null, ChecklistFormat.CSV, "out.csv"));
        assertNotNull(presenter.errorMessage);

        ObservationSession emptySession = new ObservationSession(
                "sess-empty", Instant.parse("2026-10-15T02:00:00Z"),
                43.65, -79.38, SCOPE, "Clear", false, List.of());
        interactor.execute(new ExportChecklistInputData(emptySession, ChecklistFormat.CSV, "out.csv"));
        assertTrue(presenter.errorMessage.contains("empty"));

        interactor.execute(new ExportChecklistInputData(SAMPLE_SESSION, null, "out.csv"));
        assertTrue(presenter.errorMessage.contains("format"));

        interactor.execute(new ExportChecklistInputData(SAMPLE_SESSION, ChecklistFormat.CSV, null));
        assertTrue(presenter.errorMessage.contains("path"));

        interactor.execute(new ExportChecklistInputData(SAMPLE_SESSION, ChecklistFormat.CSV, "   "));
        assertTrue(presenter.errorMessage.contains("path"));
        assertNull(writer.writtenPath);
    }

    @Test
    void reportsWriterFailuresGracefully() {
        RecordingWriter writer = new RecordingWriter();
        writer.failWithCause = true;
        RecordingPresenter presenter = new RecordingPresenter();
        ExportChecklistInteractor interactor = new ExportChecklistInteractor(writer, presenter);

        interactor.execute(new ExportChecklistInputData(
                SAMPLE_SESSION, ChecklistFormat.CSV, "out.csv"));
        assertTrue(presenter.errorMessage.contains("Could not export checklist"));

        writer.failWithCause = false;
        writer.failWithMessageOnly = true;
        interactor.execute(new ExportChecklistInputData(
                SAMPLE_SESSION, ChecklistFormat.MARKDOWN, "out.md"));
        assertTrue(presenter.errorMessage.contains("Could not export checklist"));
    }

    private static final class RecordingWriter implements ChecklistFileWriterInterface {

        private String writtenPath;
        private String writtenContent;
        private boolean failWithMessageOnly;
        private boolean failWithCause;

        @Override
        public void writeText(String destinationPath, String content)
                throws ChecklistExportException {
            if (failWithCause) {
                throw new ChecklistExportException("IO failure", new RuntimeException("disk full"));
            }
            if (failWithMessageOnly) {
                throw new ChecklistExportException("Access denied");
            }
            this.writtenPath = destinationPath;
            this.writtenContent = content;
        }
    }

    private static final class RecordingPresenter implements ExportChecklistOutputBoundary {

        private ExportChecklistOutputData outputData;
        private String errorMessage;

        @Override
        public void prepareSuccessView(ExportChecklistOutputData outputData) {
            this.outputData = outputData;
            this.errorMessage = null;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            this.errorMessage = errorMessage;
            this.outputData = null;
        }
    }
}
