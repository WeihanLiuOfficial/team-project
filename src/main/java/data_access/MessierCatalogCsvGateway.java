package data_access;

import entity.ObservationTarget;
import use_case.plan_session.TargetCatalogException;
import use_case.plan_session.TargetCatalogGatewayInterface;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Loads Messier deep-sky targets from a bundled classpath CSV resource or local CSV file.
 *
 * <p>Individual malformed rows are skipped so valid targets remain usable; missing files,
 * I/O failures, or catalogs with zero valid rows throw {@link TargetCatalogException}.
 */
public final class MessierCatalogCsvGateway implements TargetCatalogGatewayInterface {

    /** Default classpath location for the bundled Messier catalog CSV dataset. */
    public static final String DEFAULT_RESOURCE_PATH = "/catalog/messier_catalog.csv";

    private static final int EXPECTED_COLUMNS = 7;
    private static final int INDEX_TARGET_ID = 0;
    private static final int INDEX_NAME = 1;
    private static final int INDEX_OBJECT_TYPE = 2;
    private static final int INDEX_RA_HOURS = 3;
    private static final int INDEX_DEC_DEG = 4;
    private static final int INDEX_MAGNITUDE = 5;
    private static final int INDEX_ANGULAR_SIZE = 6;
    private static final String HEADER_PREFIX = "target_id";
    private static final String COMMENT_PREFIX = "#";

    private final String resourcePath;
    private final Path filePath;

    /**
     * Constructs a gateway reading the default bundled Messier catalog CSV resource.
     */
    public MessierCatalogCsvGateway() {
        this(DEFAULT_RESOURCE_PATH);
    }

    /**
     * Constructs a gateway reading a CSV dataset from the given classpath resource path.
     *
     * @param resourcePath non-blank classpath resource path (e.g., {@code /catalog/messier_catalog.csv})
     * @throws IllegalArgumentException if {@code resourcePath} is null or blank
     */
    public MessierCatalogCsvGateway(String resourcePath) {
        if (resourcePath == null || resourcePath.trim().isEmpty()) {
            throw new IllegalArgumentException("Catalog resource path must not be null or blank.");
        }
        this.resourcePath = resourcePath.trim();
        this.filePath = null;
    }

    /**
     * Constructs a gateway reading a CSV dataset from a local filesystem {@link Path}.
     *
     * @param filePath non-null path to a local CSV file
     */
    public MessierCatalogCsvGateway(Path filePath) {
        this.filePath = Objects.requireNonNull(filePath, "Catalog file path must not be null.");
        this.resourcePath = null;
    }

    @Override
    public List<ObservationTarget> loadTargets() throws TargetCatalogException {
        try (InputStream stream = openStream();
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            List<ObservationTarget> targets = parseCsv(reader);
            if (targets.isEmpty()) {
                throw new TargetCatalogException("Catalog contained no valid observation targets.");
            }
            return List.copyOf(targets);
        } catch (IOException exception) {
            throw new TargetCatalogException("Failed to read Messier target catalog.", exception);
        }
    }

    private InputStream openStream() throws IOException, TargetCatalogException {
        if (filePath != null) {
            return Files.newInputStream(filePath);
        }
        InputStream stream = MessierCatalogCsvGateway.class.getResourceAsStream(resourcePath);
        if (stream == null) {
            throw new TargetCatalogException("Catalog resource not found: " + resourcePath);
        }
        return stream;
    }

    private static List<ObservationTarget> parseCsv(BufferedReader reader) throws IOException {
        List<ObservationTarget> targets = new ArrayList<>();
        String rawLine;
        boolean headerChecked = false;
        while ((rawLine = reader.readLine()) != null) {
            String line = rawLine.trim();
            if (line.isEmpty() || line.startsWith(COMMENT_PREFIX)) {
                continue;
            }
            if (!headerChecked) {
                headerChecked = true;
                if (line.toLowerCase().startsWith(HEADER_PREFIX)) {
                    continue;
                }
            }
            ObservationTarget parsed = parseRow(line);
            if (parsed != null) {
                targets.add(parsed);
            }
        }
        return targets;
    }

    private static ObservationTarget parseRow(String line) {
        String[] parts = line.split(",", -1);
        if (parts.length != EXPECTED_COLUMNS) {
            return null;
        }
        try {
            String targetId = parts[INDEX_TARGET_ID].trim();
            String name = parts[INDEX_NAME].trim();
            String objectType = parts[INDEX_OBJECT_TYPE].trim();
            double raHours = Double.parseDouble(parts[INDEX_RA_HOURS].trim());
            double decDeg = Double.parseDouble(parts[INDEX_DEC_DEG].trim());
            double magnitude = Double.parseDouble(parts[INDEX_MAGNITUDE].trim());
            double angularSizeArcsec = Double.parseDouble(parts[INDEX_ANGULAR_SIZE].trim());
            return new ObservationTarget(
                    targetId, name, objectType, raHours, decDeg, magnitude, angularSizeArcsec);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
