package use_case.plan_session;

import entity.ObservationSession;
import entity.ObservationTarget;
import entity.TargetEvaluation;
import entity.TelescopeEquipment;
import use_case.manage_equipment.EquipmentDataAccessInterface;
import use_case.manage_equipment.EquipmentStorageException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Core use case interactor that validates observer parameters, computes target altitudes,
 * queries sky conditions, evaluates targets via an injected {@link TargetEvaluationStrategy},
 * and gracefully degrades to optical-only ranking when weather forecasts are unavailable.
 */
public final class PlanSessionInteractor implements PlanSessionInputBoundary {

    /** Banner text shown when 7Timer! ASTRO is unavailable and optical-only fallback runs. */
    public static final String OFFLINE_FALLBACK_BANNER =
            "Weather service unavailable - showing optical-only plan.";

    private static final double MIN_ALTITUDE_CUTOFF_DEG = 0.0;
    private static final double MAX_ALTITUDE_CUTOFF_DEG = 90.0;

    private static final Comparator<ObservationTarget> TARGET_RANK_ORDER =
            Comparator.comparingDouble(PlanSessionInteractor::extractScore).reversed()
                    .thenComparing(
                            Comparator.comparingDouble(PlanSessionInteractor::extractAltitude)
                                    .reversed())
                    .thenComparing(ObservationTarget::getTargetId);

    private final EquipmentDataAccessInterface equipmentDataAccess;
    private final TargetCatalogGatewayInterface catalogGateway;
    private final WeatherGatewayInterface weatherGateway;
    private final TargetEvaluationStrategy weatherStrategy;
    private final TargetEvaluationStrategy fallbackStrategy;
    private final PlanSessionOutputBoundary presenter;
    private final PositionalAstronomyCalculator astronomyCalculator;

    /**
     * Constructs a {@code PlanSessionInteractor} with all segregated ports and strategies.
     *
     * @param equipmentDataAccess non-null equipment persistence port
     * @param catalogGateway non-null celestial catalog gateway
     * @param weatherGateway non-null weather forecast gateway
     * @param weatherStrategy non-null strategy used when sky conditions are available
     * @param fallbackStrategy non-null strategy used when weather lookup fails
     * @param presenter non-null session planning output boundary
     * @param astronomyCalculator non-null positional astronomy calculator
     */
    public PlanSessionInteractor(EquipmentDataAccessInterface equipmentDataAccess,
                                 TargetCatalogGatewayInterface catalogGateway,
                                 WeatherGatewayInterface weatherGateway,
                                 TargetEvaluationStrategy weatherStrategy,
                                 TargetEvaluationStrategy fallbackStrategy,
                                 PlanSessionOutputBoundary presenter,
                                 PositionalAstronomyCalculator astronomyCalculator) {
        this.equipmentDataAccess = Objects.requireNonNull(
                equipmentDataAccess, "Equipment data access is required.");
        this.catalogGateway = Objects.requireNonNull(
                catalogGateway, "Target catalog gateway is required.");
        this.weatherGateway = Objects.requireNonNull(
                weatherGateway, "Weather gateway is required.");
        this.weatherStrategy = Objects.requireNonNull(
                weatherStrategy, "Weather evaluation strategy is required.");
        this.fallbackStrategy = Objects.requireNonNull(
                fallbackStrategy, "Fallback evaluation strategy is required.");
        this.presenter = Objects.requireNonNull(
                presenter, "Session planner presenter is required.");
        this.astronomyCalculator = Objects.requireNonNull(
                astronomyCalculator, "Positional astronomy calculator is required.");
    }

    /**
     * Constructs a {@code PlanSessionInteractor} using a default
     * {@link PositionalAstronomyCalculator}.
     *
     * @param equipmentDataAccess non-null equipment persistence port
     * @param catalogGateway non-null celestial catalog gateway
     * @param weatherGateway non-null weather forecast gateway
     * @param weatherStrategy non-null strategy used when sky conditions are available
     * @param fallbackStrategy non-null strategy used when weather lookup fails
     * @param presenter non-null session planning output boundary
     */
    public PlanSessionInteractor(EquipmentDataAccessInterface equipmentDataAccess,
                                 TargetCatalogGatewayInterface catalogGateway,
                                 WeatherGatewayInterface weatherGateway,
                                 TargetEvaluationStrategy weatherStrategy,
                                 TargetEvaluationStrategy fallbackStrategy,
                                 PlanSessionOutputBoundary presenter) {
        this(equipmentDataAccess, catalogGateway, weatherGateway, weatherStrategy,
                fallbackStrategy, presenter, new PositionalAstronomyCalculator());
    }

    @Override
    public void execute(PlanSessionInputData inputData) {
        String validationError = validateInput(inputData);
        if (validationError != null) {
            presenter.prepareFailView(validationError);
            return;
        }

        TelescopeEquipment equipment = loadEquipment(inputData.getEquipmentId().trim());
        if (equipment == null) {
            return;
        }

        List<ObservationTarget> catalogTargets = loadCatalog();
        if (catalogTargets == null) {
            return;
        }

        SkyConditions skyConditions = null;
        boolean weatherFallbackUsed = false;
        TargetEvaluationStrategy activeStrategy = weatherStrategy;
        String weatherSummary;

        try {
            skyConditions = weatherGateway.fetchSkyConditions(
                    inputData.getLatitude(),
                    inputData.getLongitude(),
                    inputData.getObservationTime());
            weatherSummary = skyConditions.getSummary();
        } catch (WeatherGatewayException exception) {
            weatherFallbackUsed = true;
            activeStrategy = fallbackStrategy;
            weatherSummary = OFFLINE_FALLBACK_BANNER;
        }

        List<ObservationTarget> rankedTargets = new ArrayList<>();
        for (ObservationTarget target : catalogTargets) {
            double altitudeDeg = astronomyCalculator.computeAltitudeDeg(
                    target,
                    inputData.getLatitude(),
                    inputData.getLongitude(),
                    inputData.getObservationTime());
            if (altitudeDeg >= inputData.getMinAltitudeDeg()) {
                ObservationTarget evaluated = activeStrategy.evaluate(
                        target, equipment, altitudeDeg, skyConditions);
                rankedTargets.add(evaluated);
            }
        }
        rankedTargets.sort(TARGET_RANK_ORDER);

        ObservationSession session = new ObservationSession(
                UUID.randomUUID().toString(),
                inputData.getObservationTime(),
                inputData.getLatitude(),
                inputData.getLongitude(),
                equipment,
                weatherSummary,
                weatherFallbackUsed,
                rankedTargets);

        String statusBanner = rankedTargets.isEmpty()
                ? weatherSummary + " No targets above " + inputData.getMinAltitudeDeg()
                        + " deg altitude cutoff."
                : weatherSummary;

        presenter.prepareSuccessView(
                new PlanSessionOutputData(session, weatherFallbackUsed, statusBanner));
    }

    private TelescopeEquipment loadEquipment(String equipmentId) {
        try {
            Optional<TelescopeEquipment> found = equipmentDataAccess.findById(equipmentId);
            if (found.isEmpty()) {
                presenter.prepareFailView("Selected telescope profile was not found.");
                return null;
            }
            return found.get();
        } catch (EquipmentStorageException exception) {
            presenter.prepareFailView("Could not read saved equipment profiles.");
            return null;
        }
    }

    private List<ObservationTarget> loadCatalog() {
        try {
            List<ObservationTarget> targets = catalogGateway.loadTargets();
            if (targets == null || targets.isEmpty()) {
                presenter.prepareFailView("Could not load the Messier target catalog.");
                return null;
            }
            return targets;
        } catch (TargetCatalogException exception) {
            presenter.prepareFailView("Could not load the Messier target catalog.");
            return null;
        }
    }

    private static String validateInput(PlanSessionInputData inputData) {
        if (inputData == null) {
            return "Please provide observation session parameters.";
        }
        if (inputData.getEquipmentId() == null || inputData.getEquipmentId().trim().isEmpty()) {
            return "Please select or add a telescope profile first.";
        }
        if (!isWithinRange(inputData.getLatitude(),
                ObservationSession.MIN_LATITUDE_DEG, ObservationSession.MAX_LATITUDE_DEG)) {
            return "Latitude must be between -90 and 90 degrees.";
        }
        if (!isWithinRange(inputData.getLongitude(),
                ObservationSession.MIN_LONGITUDE_DEG, ObservationSession.MAX_LONGITUDE_DEG)) {
            return "Longitude must be between -180 and 180 degrees.";
        }
        if (inputData.getObservationTime() == null) {
            return "Please select an observation date and time.";
        }
        if (!isWithinRange(inputData.getMinAltitudeDeg(),
                MIN_ALTITUDE_CUTOFF_DEG, MAX_ALTITUDE_CUTOFF_DEG)) {
            return "Minimum altitude must be between 0 and 90 degrees.";
        }
        return null;
    }

    private static boolean isWithinRange(double value, double min, double max) {
        return Double.isFinite(value) && value >= min && value <= max;
    }

    private static double extractScore(ObservationTarget target) {
        TargetEvaluation eval = target.getEvaluation().get();
        return eval.getViewingScore();
    }

    private static double extractAltitude(ObservationTarget target) {
        TargetEvaluation eval = target.getEvaluation().get();
        return eval.getAltitudeDeg();
    }
}
