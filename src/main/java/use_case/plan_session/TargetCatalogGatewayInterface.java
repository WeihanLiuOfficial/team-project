package use_case.plan_session;

import entity.ObservationTarget;

import java.util.List;

/**
 * Segregated gateway port for loading catalogued deep-sky observation targets
 * (for example, the bundled Messier CSV catalog).
 */
public interface TargetCatalogGatewayInterface {

    /**
     * Loads all valid catalog targets.
     *
     * @return non-null list of unevaluated {@link ObservationTarget} entries
     * @throws TargetCatalogException if the catalog cannot be read or parsed
     */
    List<ObservationTarget> loadTargets() throws TargetCatalogException;
}
