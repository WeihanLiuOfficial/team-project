package data_access;

import use_case.plan_session.SkyConditions;
import use_case.plan_session.WeatherGatewayException;
import use_case.plan_session.WeatherGatewayInterface;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

/**
 * Fetches astronomical cloud cover, seeing, and transparency forecasts from the
 * 7Timer! ASTRO HTTP endpoint.
 */
public final class SevenTimerWeatherGateway implements WeatherGatewayInterface {

    private static final URI DEFAULT_BASE_URI =
            URI.create("https://www.7timer.info/bin/astro.php");
    private static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration DEFAULT_REQUEST_TIMEOUT = Duration.ofSeconds(15);
    private static final int HTTP_OK = 200;

    private final HttpClient httpClient;
    private final URI baseUri;
    private final Duration requestTimeout;
    private final SevenTimerAstroParser parser;

    /**
     * Constructs a {@code SevenTimerWeatherGateway} pointing at the public 7Timer! ASTRO API.
     */
    public SevenTimerWeatherGateway() {
        this(
                HttpClient.newBuilder()
                        .connectTimeout(DEFAULT_CONNECT_TIMEOUT)
                        .followRedirects(HttpClient.Redirect.NORMAL)
                        .build(),
                DEFAULT_BASE_URI,
                DEFAULT_REQUEST_TIMEOUT);
    }

    /**
     * Package-private constructor allowing offline loopback HTTP tests with custom timeouts.
     *
     * @param httpClient non-null Java HTTP client
     * @param baseUri non-null endpoint URI
     * @param requestTimeout non-null positive request timeout
     */
    SevenTimerWeatherGateway(HttpClient httpClient, URI baseUri, Duration requestTimeout) {
        this.httpClient = Objects.requireNonNull(httpClient, "HTTP client is required.");
        this.baseUri = Objects.requireNonNull(baseUri, "Base URI is required.");
        this.requestTimeout = Objects.requireNonNull(requestTimeout, "Request timeout is required.");
        this.parser = new SevenTimerAstroParser();
    }

    @Override
    public SkyConditions fetchSkyConditions(double latitude,
                                            double longitude,
                                            Instant observationTime)
            throws WeatherGatewayException {
        String query = String.format(
                Locale.ROOT,
                "?lon=%.4f&lat=%.4f&ac=0&unit=metric&output=json&tzshift=0",
                longitude,
                latitude);
        URI requestUri = URI.create(baseUri.toString() + query);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(requestUri)
                .timeout(requestTimeout)
                .GET()
                .build();

        try {
            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != HTTP_OK) {
                throw new WeatherGatewayException(
                        "7Timer! ASTRO request failed with HTTP status "
                                + response.statusCode() + ".");
            }
            return parser.parse(response.body(), observationTime);
        } catch (HttpTimeoutException exception) {
            throw new WeatherGatewayException("7Timer! ASTRO request timed out.", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new WeatherGatewayException("7Timer! ASTRO request was interrupted.", exception);
        } catch (IOException exception) {
            throw new WeatherGatewayException("Unable to reach 7Timer! ASTRO service.", exception);
        }
    }
}
