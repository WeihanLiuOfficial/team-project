package data_access;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Objects;
import use_case.scan_hazards.HazardFeed;
import use_case.scan_hazards.HazardScanException;
import use_case.scan_hazards.ScanHazardsDataAccessInterface;

/**
 * Retrieves close approaches of near-Earth asteroids from the NASA NeoWs feed API.
 *
 * <p>HTTP 4xx (invalid key, rate limit) is reported as {@code REJECTED}; no connection, a
 * timeout, any other status or a broken response is reported as {@code UNREACHABLE}.
 *
 * <p>The API key is sent in the {@code X-Api-Key} header, never in the URL, so it cannot
 * appear in a URL, a log line or an exception message.
 */
public final class NeoWsHazardDataAccessObject implements ScanHazardsDataAccessInterface {

    private static final URI API_BASE = URI.create("https://api.nasa.gov/neo/rest/v1/");
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);
    private static final int HTTP_OK = 200;
    private static final int FIRST_CLIENT_ERROR = 400;
    private static final int FIRST_SERVER_ERROR = 500;

    private final String apiKey;
    private final HttpClient client;
    private final URI baseUri;
    private final Duration requestTimeout;
    private final NeoWsFeedParser parser = new NeoWsFeedParser();

    /**
     * Creates a data access object for the real NASA API.
     *
     * @param apiKey the NASA API key, read from the {@code NASA_API_KEY} environment variable
     * @throws IllegalArgumentException if the key is missing or blank
     */
    public NeoWsHazardDataAccessObject(String apiKey) {
        this(apiKey, HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build(), API_BASE,
                REQUEST_TIMEOUT);
    }

    /** Allows tests in this package to use a local HTTP server and a short timeout. */
    NeoWsHazardDataAccessObject(String apiKey, HttpClient client, URI baseUri,
                                Duration requestTimeout) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("A NASA API key is required.");
        }
        this.apiKey = apiKey.strip();
        this.client = Objects.requireNonNull(client);
        this.baseUri = Objects.requireNonNull(baseUri);
        this.requestTimeout = Objects.requireNonNull(requestTimeout);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Both dates must be non-null; the use case checks this before calling.
     */
    @Override
    public HazardFeed fetchHazards(LocalDate startDate, LocalDate endDate)
            throws HazardScanException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(baseUri.resolve("feed?start_date=" + startDate + "&end_date=" + endDate))
                .header("X-Api-Key", apiKey)
                .timeout(requestTimeout)
                .GET()
                .build();

        HttpResponse<String> response;
        try {
            response = client.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        }
        catch (IOException exception) {
            throw unreachable("Could not connect to NASA.", exception);
        }
        catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw unreachable("The NASA request was interrupted.", exception);
        }

        int status = response.statusCode();
        if (status >= FIRST_CLIENT_ERROR && status < FIRST_SERVER_ERROR) {
            throw new HazardScanException(HazardScanException.Reason.REJECTED,
                    "NASA rejected the request with HTTP status " + status + ".");
        }
        if (status != HTTP_OK) {
            throw unreachable("NASA answered with HTTP status " + status + ".", null);
        }
        return parser.parse(response.body());
    }

    private static HazardScanException unreachable(String message, Throwable cause) {
        return new HazardScanException(HazardScanException.Reason.UNREACHABLE, message, cause);
    }
}
