package use_case.plan_session;

import entity.ObservationSession;
import entity.ObservationTarget;
import entity.TargetEvaluation;
import entity.TelescopeEquipment;
import entity.VisibilityStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import use_case.manage_equipment.EquipmentDataAccessInterface;
import use_case.manage_equipment.EquipmentStorageException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlanSessionInteractorTest {

    private static final Instant SPEC_TIME = Instant.parse("2026-10-15T02:00:00Z");
    private static final double TORONTO_LAT = 43.65;
    private static final double TORONTO_LON = -79.38;

    private static final TelescopeEquipment SCOPE_200 =
            new TelescopeEquipment("eq-200", "200mm Dobsonian", 200.0, 1200.0, 25.0);

    private static final TelescopeEquipment SCOPE_50 =
            new TelescopeEquipment("eq-50", "50mm Refractor", 50.0, 600.0, 25.0);

    private static final ObservationTarget M31 = new ObservationTarget(
            "M31", "Andromeda Galaxy", "Galaxy", 0.7122, 41.27, 3.44, 10680.0);
    private static final ObservationTarget M57 = new ObservationTarget(
            "M57", "Ring Nebula", "Planetary Nebula", 18.8931, 33.03, 8.80, 86.0);
    private static final ObservationTarget M13 = new ObservationTarget(
            "M13", "Hercules Cluster", "Globular Cluster", 16.6947, 36.46, 5.80, 1200.0);
    private static final ObservationTarget M76 = new ObservationTarget(
            "M76", "Little Dumbbell", "Planetary Nebula", 1.7053, 51.57, 10.10, 162.0);
    private static final ObservationTarget M42_BELOW_HORIZON = new ObservationTarget(
            "M42", "Orion Nebula", "Nebula", 5.5881, -5.39, 4.00, 5100.0);

    @Test
    void generatesWeatherAugmentedRankedSessionAndFiltersBelowHorizon() {
        StubEquipmentDao equipmentDao = new StubEquipmentDao(SCOPE_200);
        TargetCatalogGatewayInterface catalog = () -> List.of(
                M76, M42_BELOW_HORIZON, M13, M57, M31);
        WeatherGatewayInterface weather = (lat, lon, time) -> new SkyConditions(5, 4, 4);
        RecordingPresenter presenter = new RecordingPresenter();

        PlanSessionInteractor interactor = new PlanSessionInteractor(
                equipmentDao,
                catalog,
                weather,
                new WeatherAugmentedStrategy(),
                new OpticalOnlyStrategy(),
                presenter);

        interactor.execute(new PlanSessionInputData(
                " eq-200 ", TORONTO_LAT, TORONTO_LON, SPEC_TIME));

        assertNull(presenter.errorMessage);
        assertNotNull(presenter.outputData);
        assertFalse(presenter.outputData.isWeatherFallbackUsed());
        assertTrue(presenter.outputData.getStatusBanner().startsWith("Partly cloudy"));

        ObservationSession session = presenter.outputData.getSession();
        assertFalse(session.isOfflineFallback());
        assertEquals(SCOPE_200, session.getEquipment());
        assertEquals(4, session.getPlannedTargets().size());
        assertEquals("M31", session.getPlannedTargets().get(0).getTargetId());
        assertEquals("M57", session.getPlannedTargets().get(1).getTargetId());
        assertEquals("M13", session.getPlannedTargets().get(2).getTargetId());
        assertEquals("M76", session.getPlannedTargets().get(3).getTargetId());
        assertEquals(50.91,
                session.getPlannedTargets().get(0).getEvaluation().get().getViewingScore(), 0.05);
    }

    @Test
    void gracefullyFallsBackToOpticalOnlyStrategyWhenWeatherFails() {
        StubEquipmentDao equipmentDao = new StubEquipmentDao(SCOPE_50);
        ObservationTarget tooFaint = new ObservationTarget(
                "FAINT", "Dim Galaxy", "Galaxy", 0.7122, 41.27, 12.00, 120.0);
        ObservationTarget subRayleigh = new ObservationTarget(
                "TINY", "Compact Nebula", "Nebula", 0.7122, 41.27, 8.00, 2.0);
        TargetCatalogGatewayInterface catalog = () -> List.of(tooFaint, subRayleigh, M76);
        WeatherGatewayInterface failingWeather = (lat, lon, time) -> {
            throw new WeatherGatewayException("7Timer timeout", new RuntimeException("timeout"));
        };
        RecordingPresenter presenter = new RecordingPresenter();

        PlanSessionInteractor interactor = new PlanSessionInteractor(
                equipmentDao,
                catalog,
                failingWeather,
                new WeatherAugmentedStrategy(),
                new OpticalOnlyStrategy(),
                presenter);

        interactor.execute(new PlanSessionInputData(
                "eq-50", TORONTO_LAT, TORONTO_LON, SPEC_TIME, 15.0));

        assertNull(presenter.errorMessage);
        assertNotNull(presenter.outputData);
        assertTrue(presenter.outputData.isWeatherFallbackUsed());
        assertEquals(PlanSessionInteractor.OFFLINE_FALLBACK_BANNER,
                presenter.outputData.getStatusBanner());

        ObservationSession session = presenter.outputData.getSession();
        assertTrue(session.isOfflineFallback());
        assertEquals(3, session.getPlannedTargets().size());

        ObservationTarget topTarget = session.getPlannedTargets().get(0);
        assertEquals("M76", topTarget.getTargetId());
        TargetEvaluation m76Eval = topTarget.getEvaluation().get();
        assertEquals(VisibilityStatus.FAINT, m76Eval.getVisibilityStatus());
        assertEquals(47.77, m76Eval.getViewingScore(), 0.05);

        assertEquals("FAINT", session.getPlannedTargets().get(1).getTargetId());
        assertEquals(VisibilityStatus.OUT_OF_REACH,
                session.getPlannedTargets().get(1).getEvaluation().get().getVisibilityStatus());
        assertEquals("TINY", session.getPlannedTargets().get(2).getTargetId());
    }

    @Test
    void breaksTiesByAltitudeDescendingThenTargetIdAscendingAndHandlesEmptyWindow() {
        StubEquipmentDao equipmentDao = new StubEquipmentDao(SCOPE_50);
        ObservationTarget lowOutOfReach = new ObservationTarget(
                "M10", "Low Out", "Galaxy", 16.6947, 36.46, 12.50, 120.0);
        ObservationTarget highOutOfReachB = new ObservationTarget(
                "M20", "High B", "Galaxy", 0.7122, 41.27, 12.50, 120.0);
        ObservationTarget highOutOfReachA = new ObservationTarget(
                "M05", "High A", "Galaxy", 0.7122, 41.27, 12.50, 120.0);
        TargetCatalogGatewayInterface catalog = () -> List.of(
                lowOutOfReach, highOutOfReachB, highOutOfReachA);
        WeatherGatewayInterface weather = (lat, lon, time) -> {
            throw new WeatherGatewayException("Offline");
        };
        RecordingPresenter presenter = new RecordingPresenter();

        PlanSessionInteractor interactor = new PlanSessionInteractor(
                equipmentDao, catalog, weather,
                new WeatherAugmentedStrategy(), new OpticalOnlyStrategy(), presenter);

        interactor.execute(new PlanSessionInputData(
                "eq-50", TORONTO_LAT, TORONTO_LON, SPEC_TIME, 15.0));

        List<ObservationTarget> ranked = presenter.outputData.getSession().getPlannedTargets();
        assertEquals("M05", ranked.get(0).getTargetId());
        assertEquals("M20", ranked.get(1).getTargetId());
        assertEquals("M10", ranked.get(2).getTargetId());

        interactor.execute(new PlanSessionInputData(
                "eq-50", TORONTO_LAT, TORONTO_LON, SPEC_TIME, 85.0));
        assertTrue(presenter.outputData.getSession().getPlannedTargets().isEmpty());
        assertTrue(presenter.outputData.getStatusBanner().contains("No targets above 85.0 deg"));
    }

    @ParameterizedTest
    @CsvSource({
            "'',     43.65,  -79.38,  15.0",
            "'   ',  43.65,  -79.38,  15.0",
            "eq-200, -90.1,  -79.38,  15.0",
            "eq-200,  90.1,  -79.38,  15.0",
            "eq-200, NaN,    -79.38,  15.0",
            "eq-200, 43.65, -180.1,   15.0",
            "eq-200, 43.65,  180.1,   15.0",
            "eq-200, 43.65, Infinity, 15.0",
            "eq-200, 43.65,  -79.38,  -0.1",
            "eq-200, 43.65,  -79.38,  90.1",
            "eq-200, 43.65,  -79.38,  NaN"
    })
    void rejectsInvalidInputsBeforeCallingGateways(String equipmentId,
                                                   double latitude,
                                                   double longitude,
                                                   double minAltitudeDeg) {
        StubEquipmentDao equipmentDao = new StubEquipmentDao(SCOPE_200);
        TargetCatalogGatewayInterface catalog = () -> {
            throw new AssertionError("Catalog should not be called on invalid input.");
        };
        WeatherGatewayInterface weather = (lat, lon, time) -> {
            throw new AssertionError("Weather should not be called on invalid input.");
        };
        RecordingPresenter presenter = new RecordingPresenter();
        PlanSessionInteractor interactor = new PlanSessionInteractor(
                equipmentDao, catalog, weather,
                new WeatherAugmentedStrategy(), new OpticalOnlyStrategy(), presenter);

        interactor.execute(new PlanSessionInputData(
                equipmentId, latitude, longitude, SPEC_TIME, minAltitudeDeg));

        assertNull(presenter.outputData);
        assertNotNull(presenter.errorMessage);
    }

    @Test
    void rejectsNullInputNullEquipmentIdAndNullTimestamp() {
        StubEquipmentDao equipmentDao = new StubEquipmentDao(SCOPE_200);
        TargetCatalogGatewayInterface catalog = () -> List.of(M31);
        WeatherGatewayInterface weather = (lat, lon, time) -> new SkyConditions(1, 1, 1);
        RecordingPresenter presenter = new RecordingPresenter();
        PlanSessionInteractor interactor = new PlanSessionInteractor(
                equipmentDao, catalog, weather,
                new WeatherAugmentedStrategy(), new OpticalOnlyStrategy(), presenter);

        interactor.execute(null);
        assertNotNull(presenter.errorMessage);

        interactor.execute(new PlanSessionInputData(null, TORONTO_LAT, TORONTO_LON, SPEC_TIME));
        assertNotNull(presenter.errorMessage);

        interactor.execute(new PlanSessionInputData("eq-200", TORONTO_LAT, TORONTO_LON, null));
        assertNotNull(presenter.errorMessage);
    }

    @Test
    void reportsMissingEquipmentStorageErrorsAndCatalogFailures() {
        StubEquipmentDao equipmentDao = new StubEquipmentDao();
        TargetCatalogGatewayInterface validCatalog = () -> List.of(M31);
        WeatherGatewayInterface weather = (lat, lon, time) -> new SkyConditions(1, 1, 1);
        RecordingPresenter presenter = new RecordingPresenter();

        PlanSessionInteractor interactor = new PlanSessionInteractor(
                equipmentDao, validCatalog, weather,
                new WeatherAugmentedStrategy(), new OpticalOnlyStrategy(), presenter);

        interactor.execute(new PlanSessionInputData("missing", TORONTO_LAT, TORONTO_LON, SPEC_TIME));
        assertTrue(presenter.errorMessage.contains("not found"));

        equipmentDao.failOnRead = true;
        interactor.execute(new PlanSessionInputData("eq-200", TORONTO_LAT, TORONTO_LON, SPEC_TIME));
        assertTrue(presenter.errorMessage.contains("Could not read saved equipment"));

        StubEquipmentDao validEquipmentDao = new StubEquipmentDao(SCOPE_200);
        PlanSessionInteractor emptyCatalogInteractor = new PlanSessionInteractor(
                validEquipmentDao, List::of, weather,
                new WeatherAugmentedStrategy(), new OpticalOnlyStrategy(), presenter);
        emptyCatalogInteractor.execute(
                new PlanSessionInputData("eq-200", TORONTO_LAT, TORONTO_LON, SPEC_TIME));
        assertTrue(presenter.errorMessage.contains("Messier target catalog"));

        PlanSessionInteractor nullCatalogInteractor = new PlanSessionInteractor(
                validEquipmentDao, () -> null, weather,
                new WeatherAugmentedStrategy(), new OpticalOnlyStrategy(), presenter);
        nullCatalogInteractor.execute(
                new PlanSessionInputData("eq-200", TORONTO_LAT, TORONTO_LON, SPEC_TIME));
        assertTrue(presenter.errorMessage.contains("Messier target catalog"));

        PlanSessionInteractor failingCatalogInteractor = new PlanSessionInteractor(
                validEquipmentDao,
                () -> {
                    throw new TargetCatalogException("Missing CSV");
                },
                weather, new WeatherAugmentedStrategy(), new OpticalOnlyStrategy(), presenter);
        failingCatalogInteractor.execute(
                new PlanSessionInputData("eq-200", TORONTO_LAT, TORONTO_LON, SPEC_TIME));
        assertTrue(presenter.errorMessage.contains("Messier target catalog"));

        PlanSessionInteractor causeCatalogInteractor = new PlanSessionInteractor(
                validEquipmentDao,
                () -> {
                    throw new TargetCatalogException("CSV IO error", new RuntimeException("IO"));
                },
                weather, new WeatherAugmentedStrategy(), new OpticalOnlyStrategy(), presenter);
        causeCatalogInteractor.execute(
                new PlanSessionInputData("eq-200", TORONTO_LAT, TORONTO_LON, SPEC_TIME));
        assertTrue(presenter.errorMessage.contains("Messier target catalog"));
    }

    private static final class StubEquipmentDao implements EquipmentDataAccessInterface {

        private final Map<String, TelescopeEquipment> storage = new LinkedHashMap<>();
        private boolean failOnRead;

        private StubEquipmentDao(TelescopeEquipment... profiles) {
            for (TelescopeEquipment profile : profiles) {
                storage.put(profile.getId(), profile);
            }
        }

        @Override
        public List<TelescopeEquipment> findAll() {
            return List.copyOf(storage.values());
        }

        @Override
        public Optional<TelescopeEquipment> findById(String equipmentId)
                throws EquipmentStorageException {
            if (failOnRead) {
                throw new EquipmentStorageException("Read failed");
            }
            return Optional.ofNullable(storage.get(equipmentId));
        }

        @Override
        public void save(TelescopeEquipment equipment) {
            storage.put(equipment.getId(), equipment);
        }

        @Override
        public boolean deleteById(String equipmentId) {
            return storage.remove(equipmentId) != null;
        }
    }

    private static final class RecordingPresenter implements PlanSessionOutputBoundary {

        private PlanSessionOutputData outputData;
        private String errorMessage;

        @Override
        public void prepareSuccessView(PlanSessionOutputData outputData) {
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
