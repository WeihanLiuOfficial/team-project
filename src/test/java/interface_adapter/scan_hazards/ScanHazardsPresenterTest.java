package interface_adapter.scan_hazards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.CelestialHazard;
import entity.ThreatLevel;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import use_case.scan_hazards.ScanHazardsOutputData;

class ScanHazardsPresenterTest {

    private static final CelestialHazard CB21 = new CelestialHazard("2138971",
            "138971 (2001 CB21)", LocalDate.of(2026, 12, 7), 800, 884, 10.2, 21.05, true);
    private static final CelestialHazard SMALL = new CelestialHazard("3", "(2026 AB)",
            LocalDate.of(2026, 12, 3), 18, 18, 19, 1, false);

    private final ScanHazardsViewModel viewModel = new ScanHazardsViewModel();
    private final ScanHazardsPresenter presenter = new ScanHazardsPresenter(viewModel);

    @Test
    void formatsEachHazardAsRow() {
        presenter.prepareSuccessView(output(List.of(CB21), 0));

        HazardRow row = viewModel.getState().getRows().get(0);
        assertSame(CB21, row.getHazard());
        assertEquals("2138971", row.getId());
        assertEquals("138971 (2001 CB21)", row.getName());
        assertEquals("2026-12-07", row.getApproachDate());
        assertEquals("842", row.getDiameterMeters());
        assertEquals("10.2", row.getVelocityKmPerSecond());
        assertEquals("21.1", row.getMissDistanceLunar());
        assertEquals("8,091,620", row.getMissDistanceKilometers());
        assertEquals("Yes", row.getNasaHazardous());
        assertEquals("1.72", row.getKhi());
        assertEquals("CRITICAL", row.getThreatLevel());
    }

    @Test
    void keepsRowOrderAndMarksUnflaggedHazards() {
        presenter.prepareSuccessView(output(List.of(CB21, SMALL), 0));

        List<HazardRow> rows = viewModel.getState().getRows();
        assertEquals("138971 (2001 CB21)", rows.get(0).getName());
        assertEquals("(2026 AB)", rows.get(1).getName());
        assertEquals("No", rows.get(1).getNasaHazardous());
        assertEquals("-1.43", rows.get(1).getKhi());
    }

    @Test
    void khiJustBelowZeroIsShownBelowZeroToMatchItsLevel() {
        CelestialHazard nearReference = new CelestialHazard("4", "Near", LocalDate.of(2026, 12, 3),
                139.9, 139.9, 20, 19.5, false);

        presenter.prepareSuccessView(output(List.of(nearReference), 0));

        HazardRow row = viewModel.getState().getRows().get(0);
        assertEquals("-0.01", row.getKhi());
        assertEquals("WATCH", row.getThreatLevel());
    }

    @Test
    void summarisesCountsPerThreatLevel() {
        presenter.prepareSuccessView(output(List.of(CB21, SMALL), 0));

        assertEquals("Found 2 asteroids: 1 CRITICAL, 0 WARNING, 0 WATCH, 1 NORMAL.",
                viewModel.getState().getMessage());
        assertFalse(viewModel.getState().isError());
    }

    @Test
    void usesSingularForOneAsteroid() {
        presenter.prepareSuccessView(output(List.of(CB21), 0));

        assertEquals("Found 1 asteroid: 1 CRITICAL, 0 WARNING, 0 WATCH, 0 NORMAL.",
                viewModel.getState().getMessage());
    }

    @Test
    void emptyResultShowsNoAsteroidsMessage() {
        presenter.prepareSuccessView(output(List.of(), 0));

        assertTrue(viewModel.getState().getRows().isEmpty());
        assertEquals("No asteroids found for this window.", viewModel.getState().getMessage());
    }

    @Test
    void notesSkippedRecords() {
        presenter.prepareSuccessView(output(List.of(CB21), 3));

        assertTrue(viewModel.getState().getMessage()
                .endsWith(" 3 records skipped due to incomplete data."));
    }

    @Test
    void notesSkippedRecordEvenWhenNothingIsFound() {
        presenter.prepareSuccessView(output(List.of(), 1));

        assertEquals("No asteroids found for this window."
                + " 1 record skipped due to incomplete data.", viewModel.getState().getMessage());
    }

    @Test
    void failureKeepsPreviousResults() {
        presenter.prepareSuccessView(output(List.of(CB21), 0));

        presenter.prepareFailView("Could not reach NASA. Please try again.");

        assertEquals(1, viewModel.getState().getRows().size());
        assertEquals("Could not reach NASA. Please try again.", viewModel.getState().getMessage());
        assertTrue(viewModel.getState().isError());
    }

    @Test
    void notifiesListenersOnEveryChange() {
        List<String> events = new ArrayList<>();
        viewModel.addPropertyChangeListener(event -> events.add(event.getPropertyName()));

        presenter.prepareSuccessView(output(List.of(), 0));
        viewModel.setMessage("Scanning...", false);

        assertEquals(List.of("state", "state"), events);
    }

    @Test
    void removedListenerIsNotNotified() {
        List<String> events = new ArrayList<>();
        java.beans.PropertyChangeListener listener = event -> events.add("called");
        viewModel.addPropertyChangeListener(listener);
        viewModel.removePropertyChangeListener(listener);

        viewModel.setMessage("Scanning...", false);

        assertTrue(events.isEmpty());
    }

    @Test
    void initialStateInvitesUserToScan() {
        assertTrue(viewModel.getState().getRows().isEmpty());
        assertEquals("Choose a date window (up to 7 days) and select Scan.",
                viewModel.getState().getMessage());
        assertFalse(viewModel.getState().isError());
    }

    @Test
    void stateKeepsItsOwnCopyOfRows() {
        presenter.prepareSuccessView(output(List.of(CB21), 0));

        assertThrows(UnsupportedOperationException.class,
                () -> viewModel.getState().getRows().clear());
    }

    @Test
    void rejectsMissingViewModel() {
        assertThrows(NullPointerException.class, () -> new ScanHazardsPresenter(null));
    }

    private static ScanHazardsOutputData output(List<CelestialHazard> hazards, int skipped) {
        Map<ThreatLevel, Integer> counts = new EnumMap<>(ThreatLevel.class);
        for (CelestialHazard hazard : hazards) {
            counts.merge(hazard.getThreatLevel(), 1, Integer::sum);
        }
        return new ScanHazardsOutputData(hazards, counts, skipped);
    }
}
