package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import use_case.scan_hazards.HazardFeed;
import use_case.scan_hazards.HazardScanException;

class NeoWsHazardDataAccessObjectTest {

    private static final LocalDate START = LocalDate.of(2026, 12, 1);
    private static final LocalDate END = LocalDate.of(2026, 12, 7);
    private static final String EMPTY_FEED = "{\"element_count\":0,\"near_earth_objects\":{}}";

    private HttpServer server;
    private final AtomicReference<String> receivedMethod = new AtomicReference<>();
    private final AtomicReference<String> receivedPath = new AtomicReference<>();
    private final AtomicReference<String> receivedQuery = new AtomicReference<>();
    private final AtomicReference<String> receivedApiKey = new AtomicReference<>();

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void sendsFeedRequestForTheDateWindow() throws IOException, HazardScanException {
        NeoWsHazardDataAccessObject dataAccess = startServer(200, EMPTY_FEED, "test-key");

        dataAccess.fetchHazards(START, END);

        assertEquals("GET", receivedMethod.get());
        assertEquals("/feed", receivedPath.get());
        assertEquals("start_date=2026-12-01&end_date=2026-12-07", receivedQuery.get());
    }

    @Test
    void sendsTrimmedApiKeyInHeaderNotInUrl() throws IOException, HazardScanException {
        NeoWsHazardDataAccessObject dataAccess = startServer(200, EMPTY_FEED, " secret-key ");

        dataAccess.fetchHazards(START, END);

        assertEquals("secret-key", receivedApiKey.get());
        assertFalse(receivedQuery.get().contains("secret-key"));
    }

    @Test
    void rejectionMessageDoesNotContainApiKey() throws IOException {
        NeoWsHazardDataAccessObject dataAccess = startServer(403, "{}", "secret-key");

        HazardScanException exception = assertThrows(HazardScanException.class,
                () -> dataAccess.fetchHazards(START, END));

        assertFalse(exception.getMessage().contains("secret-key"));
    }

    @Test
    void timeoutMeansNasaCouldNotBeReached() throws IOException {
        startServer(200, EMPTY_FEED, "test-key");
        server.removeContext("/");
        server.createContext("/", exchange -> {
            try {
                Thread.sleep(2_000);
            }
            catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
            exchange.close();
        });
        NeoWsHazardDataAccessObject dataAccess = new NeoWsHazardDataAccessObject("test-key",
                HttpClient.newHttpClient(), baseUri(), Duration.ofMillis(200));

        assertReason(HazardScanException.Reason.UNREACHABLE, dataAccess);
    }

    @Test
    void returnsParsedFeed() throws IOException, HazardScanException {
        String json = "{\"near_earth_objects\":{\"2026-12-02\":[{\"id\":\"1\",\"name\":\"A\","
                + "\"is_potentially_hazardous_asteroid\":false,"
                + "\"estimated_diameter\":{\"meters\":{\"estimated_diameter_min\":100,"
                + "\"estimated_diameter_max\":200}},"
                + "\"close_approach_data\":[{\"close_approach_date\":\"2026-12-02\","
                + "\"relative_velocity\":{\"kilometers_per_second\":\"12.5\"},"
                + "\"miss_distance\":{\"lunar\":\"40.1\"}}]}, \"broken\"]}}";
        NeoWsHazardDataAccessObject dataAccess = startServer(200, json, "test-key");

        HazardFeed feed = dataAccess.fetchHazards(START, END);

        assertEquals(1, feed.getHazards().size());
        assertEquals("A", feed.getHazards().get(0).getName());
        assertEquals(1, feed.getSkippedRecords());
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 401, 403, 429})
    void clientErrorStatusMeansNasaRejectedTheRequest(int status) throws IOException {
        NeoWsHazardDataAccessObject dataAccess =
                startServer(status, "{\"error\":{\"code\":\"API_KEY_INVALID\"}}", "bad-key");

        assertReason(HazardScanException.Reason.REJECTED, dataAccess);
    }

    @ParameterizedTest
    @ValueSource(ints = {302, 500, 503})
    void otherStatusMeansNasaCouldNotBeReached(int status) throws IOException {
        NeoWsHazardDataAccessObject dataAccess = startServer(status, "Server error", "test-key");

        assertReason(HazardScanException.Reason.UNREACHABLE, dataAccess);
    }

    @Test
    void malformedBodyMeansNasaCouldNotBeReached() throws IOException {
        NeoWsHazardDataAccessObject dataAccess =
                startServer(200, "<html>Maintenance</html>", "test-key");

        assertReason(HazardScanException.Reason.UNREACHABLE, dataAccess);
    }

    @Test
    void connectionFailureMeansNasaCouldNotBeReached() throws IOException {
        NeoWsHazardDataAccessObject dataAccess = startServer(200, EMPTY_FEED, "test-key");
        server.stop(0);

        assertReason(HazardScanException.Reason.UNREACHABLE, dataAccess);
    }

    @Test
    void interruptionKeepsInterruptFlagAndMeansUnreachable() throws IOException {
        NeoWsHazardDataAccessObject dataAccess = startServer(200, EMPTY_FEED, "test-key");

        Thread.currentThread().interrupt();
        try {
            assertReason(HazardScanException.Reason.UNREACHABLE, dataAccess);
            assertTrue(Thread.currentThread().isInterrupted());
        }
        finally {
            Thread.interrupted();
        }
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsMissingApiKey(String apiKey) {
        assertThrows(IllegalArgumentException.class,
                () -> new NeoWsHazardDataAccessObject(apiKey));
    }

    @Test
    void publicConstructorAcceptsKey() {
        new NeoWsHazardDataAccessObject("test-key");
    }

    // ---- Helpers ----

    private static void assertReason(HazardScanException.Reason expected,
                                     NeoWsHazardDataAccessObject dataAccess) {
        HazardScanException exception = assertThrows(HazardScanException.class,
                () -> dataAccess.fetchHazards(START, END));
        assertEquals(expected, exception.getReason());
    }

    private NeoWsHazardDataAccessObject startServer(int status, String body, String apiKey)
            throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            receivedMethod.set(exchange.getRequestMethod());
            receivedPath.set(exchange.getRequestURI().getRawPath());
            receivedQuery.set(exchange.getRequestURI().getRawQuery());
            receivedApiKey.set(exchange.getRequestHeaders().getFirst("X-Api-Key"));
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream output = exchange.getResponseBody()) {
                output.write(bytes);
            }
            finally {
                exchange.close();
            }
        });
        server.start();

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        return new NeoWsHazardDataAccessObject(apiKey, client, baseUri(), Duration.ofSeconds(5));
    }

    private URI baseUri() {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/");
    }
}
