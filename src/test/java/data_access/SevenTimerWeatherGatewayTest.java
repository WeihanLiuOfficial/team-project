package data_access;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import use_case.plan_session.SkyConditions;
import use_case.plan_session.WeatherGatewayException;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SevenTimerWeatherGatewayTest {

    private static final Instant SPEC_TIME = Instant.parse("2026-10-15T02:00:00Z");

    private HttpServer server;
    private final AtomicReference<String> receivedMethod = new AtomicReference<>();
    private final AtomicReference<String> receivedQuery = new AtomicReference<>();

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void sendsExpectedQueryParametersAndReturnsParsedSkyConditions()
            throws IOException, WeatherGatewayException {
        String responseBody = "{\"product\":\"astro\",\"init\":\"2026101500\",\"dataseries\":["
                + "{\"timepoint\":3,\"cloudcover\":2,\"seeing\":3,\"transparency\":2},"
                + "{\"timepoint\":6,\"cloudcover\":6,\"seeing\":5,\"transparency\":5}"
                + "]}";
        SevenTimerWeatherGateway gateway = startServer(200, responseBody, 0, Duration.ofSeconds(3));

        SkyConditions conditions = gateway.fetchSkyConditions(43.65, -79.38, SPEC_TIME);

        assertEquals("GET", receivedMethod.get());
        assertEquals("lon=-79.3800&lat=43.6500&ac=0&unit=metric&output=json&tzshift=0",
                receivedQuery.get());
        assertEquals(new SkyConditions(2, 3, 2), conditions);
    }

    @ParameterizedTest
    @ValueSource(ints = {404, 429, 500, 503})
    void throwsWeatherGatewayExceptionOnNon200Status(int statusCode) throws IOException {
        SevenTimerWeatherGateway gateway = startServer(
                statusCode, "Service unavailable", 0, Duration.ofSeconds(3));

        assertThrows(WeatherGatewayException.class,
                () -> gateway.fetchSkyConditions(43.65, -79.38, SPEC_TIME));
    }

    @Test
    void throwsWeatherGatewayExceptionOnMalformedBody() throws IOException {
        SevenTimerWeatherGateway gateway = startServer(
                200, "<html>Error</html>", 0, Duration.ofSeconds(3));

        assertThrows(WeatherGatewayException.class,
                () -> gateway.fetchSkyConditions(43.65, -79.38, SPEC_TIME));
    }

    @Test
    void throwsWeatherGatewayExceptionOnRequestTimeout() throws IOException {
        SevenTimerWeatherGateway gateway = startServer(
                200, "{\"dataseries\":[]}", 400, Duration.ofMillis(80));

        WeatherGatewayException thrown = assertThrows(WeatherGatewayException.class,
                () -> gateway.fetchSkyConditions(43.65, -79.38, SPEC_TIME));
        assertTrue(thrown.getMessage().contains("timed out"));
    }

    private SevenTimerWeatherGateway startServer(int statusCode,
                                                 String responseBody,
                                                 long delayMillis,
                                                 Duration requestTimeout) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/astro.php", exchange -> {
            receivedMethod.set(exchange.getRequestMethod());
            receivedQuery.set(exchange.getRequestURI().getRawQuery());
            if (delayMillis > 0) {
                try {
                    Thread.sleep(delayMillis);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                }
            }
            byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(statusCode, bytes.length);
            try (OutputStream output = exchange.getResponseBody()) {
                output.write(bytes);
            } finally {
                exchange.close();
            }
        });
        server.start();

        URI endpoint = URI.create(
                "http://127.0.0.1:" + server.getAddress().getPort() + "/astro.php");
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        return new SevenTimerWeatherGateway(client, endpoint, requestTimeout);
    }
}
