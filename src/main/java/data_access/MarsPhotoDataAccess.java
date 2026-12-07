package data_access;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import entity.MissionObservation;

import use_case.mars_journal.JournalException;
import use_case.mars_journal.PhotoDataAccess;
import use_case.mars_journal.PhotoPage;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** NASA-specific instrument mapping, response parsing and bounded metadata caching. */
public final class MarsPhotoDataAccess implements PhotoDataAccess {
    private static final int PAGE_SIZE = 12;
    private static final int CACHE_SIZE = 32;
    private static final Map<String, String> INSTRUMENTS =
            Map.of(
                    "FHAZ", "FHAZ_LEFT_A,FHAZ_RIGHT_A,FHAZ_LEFT_B,FHAZ_RIGHT_B",
                    "RHAZ", "RHAZ_LEFT_A,RHAZ_RIGHT_A,RHAZ_LEFT_B,RHAZ_RIGHT_B",
                    "NAVCAM", "NAV_LEFT_A,NAV_RIGHT_A,NAV_LEFT_B,NAV_RIGHT_B",
                    "MAST", "MAST_LEFT,MAST_RIGHT");
    private final HttpClient client;
    private final URI endpoint;
    private final Map<String, PhotoPage> cache = new LinkedHashMap<>();

    /** Creates a photo gateway using the default HTTP client and NASA metadata endpoint. */
    public MarsPhotoDataAccess() {
        this(
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(10))
                        .followRedirects(HttpClient.Redirect.NORMAL)
                        .build(),
                URI.create("https://mars.nasa.gov/api/v1/raw_image_items/"));
    }

    /** Allows an HTTP fixture server in adapter tests. */
    MarsPhotoDataAccess(HttpClient client, URI endpoint) {
        this.client = client;
        this.endpoint = endpoint;
    }

    @Override
    public synchronized PhotoPage search(int sol, String camera, int page) throws JournalException {
        String instruments = INSTRUMENTS.get(camera);
        if (sol < 0 || page < 0 || instruments == null) {
            throw new JournalException("Invalid photo query.");
        }
        String key = sol + ":" + camera + ":" + page;
        if (cache.containsKey(key)) {
            return cache.get(key);
        }
        URI uri =
                URI.create(
                        endpoint
                                + "?condition_1="
                                + encode("msl:mission:eq")
                                + "&condition_2="
                                + encode(sol + ":sol:in")
                                + "&condition_3="
                                + encode(instruments + ":instrument:in")
                                + "&per_page="
                                + PAGE_SIZE
                                + "&page="
                                + page);
        try {
            HttpRequest request =
                    HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(25)).GET().build();
            HttpResponse<String> response =
                    client.send(
                            request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                throw new JournalException(
                        "NASA returned HTTP "
                                + response.statusCode()
                                + ". Please try again later.");
            }
            PhotoPage result = parse(response.body());
            if (cache.size() >= CACHE_SIZE) {
                cache.remove(cache.keySet().iterator().next());
            }
            cache.put(key, result);
            return result;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new JournalException("Photo search was interrupted.", exception);
        } catch (IOException exception) {
            throw new JournalException("Unable to reach NASA. Check your connection.", exception);
        } catch (RuntimeException exception) {
            throw new JournalException("NASA returned invalid photo data.", exception);
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static PhotoPage parse(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        List<MissionObservation> photos = new ArrayList<>();
        for (JsonElement element : root.getAsJsonArray("items")) {
            JsonObject item = element.getAsJsonObject();
            if (!"msl".equals(item.get("mission").getAsString())) {
                throw new IllegalArgumentException("Unexpected mission.");
            }
            String url =
                    item.has("https_url") && !item.get("https_url").isJsonNull()
                            ? item.get("https_url").getAsString()
                            : item.get("url").getAsString();
            // NASA's legacy image host supports HTTPS. Redirects are followed by the image loader.
            if (url.startsWith("http://")) {
                url = "https://" + url.substring(7);
            }
            photos.add(
                    new MissionObservation(
                            item.get("id").getAsString(),
                            item.get("sol").getAsBigDecimal().intValueExact(),
                            item.get("instrument").getAsString(),
                            Instant.parse(item.get("date_taken").getAsString()),
                            url));
        }
        if (!root.get("more").getAsJsonPrimitive().isBoolean()) {
            throw new IllegalArgumentException("Missing continuation flag.");
        }
        return new PhotoPage(photos, root.get("more").getAsBoolean());
    }
}
