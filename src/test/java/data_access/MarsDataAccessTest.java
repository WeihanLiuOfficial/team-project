package data_access;

import com.sun.net.httpserver.HttpServer;
import entity.JournalEntry;
import entity.MissionObservation;
import entity.ResearchAnnotation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.mars_journal.JournalException;
import use_case.mars_journal.PhotoPage;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class MarsDataAccessTest {
    @TempDir Path directory;

    static JournalEntry entry(String id, String notes) {
        return new JournalEntry(new MissionObservation(id, 1000, "NAV_LEFT_B",
                Instant.parse("2015-05-30T16:02:29Z"), "https://example.com/image.jpg"),
                new ResearchAnnotation(id, notes, List.of(" geology ", "geology")));
    }

    @Test
    void journalSurvivesNewDaoAndUpdatesWithoutLosingOtherPhotos() throws Exception {
        Path file = directory.resolve("nested/journal.json");
        JsonJournalDataAccess dao = new JsonJournalDataAccess(file);
        assertTrue(dao.load().isEmpty());
        dao.save(entry("259315", "岩石\nlayer"));
        dao.save(entry("260106", "other"));
        dao.save(entry("259315", "revised"));
        List<JournalEntry> loaded = new JsonJournalDataAccess(file).load();
        assertEquals(2, loaded.size());
        assertEquals("revised", loaded.get(0).getAnnotation().getNotes());
        assertEquals(List.of("geology"), List.copyOf(loaded.get(0).getAnnotation().getTags()));
        assertEquals("other", loaded.get(1).getAnnotation().getNotes());
        assertEquals(1000, loaded.get(0).getPhoto().getSol());
        assertEquals(Instant.parse("2015-05-30T16:02:29Z"),
                loaded.get(0).getPhoto().getDateTaken());
    }

    @Test
    void rejectsMismatchedPhotoAndAnnotationIds() {
        assertThrows(IllegalArgumentException.class, () -> new JournalEntry(
                entry("a", "").getPhoto(), entry("b", "").getAnnotation()));
    }

    @Test
    void rejectsNullEntryComponents() {
        assertThrows(IllegalArgumentException.class,
                () -> new JournalEntry(null, entry("a", "").getAnnotation()));
        assertThrows(IllegalArgumentException.class,
                () -> new JournalEntry(entry("a", "").getPhoto(), null));
    }

    @Test
    void wrongJsonTypesDoNotSilentlyChangeNotesOrTags() throws Exception {
        Path file = directory.resolve("typed.json");
        JsonJournalDataAccess dao = new JsonJournalDataAccess(file);
        dao.save(entry("a", "notes"));
        String valid = Files.readString(file);
        for (String corrupt : List.of(valid.replace("\"notes\": \"notes\"", "\"notes\": 42"),
                valid.replace("\"geology\"", "true"),
                valid.replace("\"version\": 1", "\"version\": \"1\""))) {
            Files.writeString(file, corrupt);
            assertThrows(JournalException.class, dao::load);
            assertThrows(JournalException.class, () -> dao.save(entry("b", "new")));
            assertEquals(corrupt, Files.readString(file));
        }
    }

    @Test
    void corruptJournalIsNotOverwritten() throws Exception {
        for (String corrupt : List.of("not json", "", "{}", "null", "[{}]",
                "{\"version\":2,\"entries\":[]}")) {
            Path file = directory.resolve("bad.json");
            Files.writeString(file, corrupt);
            JsonJournalDataAccess dao = new JsonJournalDataAccess(file);
            assertThrows(JournalException.class, dao::load);
            assertThrows(JournalException.class, () -> dao.save(entry("a", "new")));
            assertEquals(corrupt, Files.readString(file));
        }
    }

    @Test
    void rejectsLenientJsonSyntaxAndPreservesOriginalBytes() throws Exception {
        Path file = directory.resolve("malformed.json");
        JsonJournalDataAccess dao = new JsonJournalDataAccess(file);
        for (String malformed : List.of("{version:1, entries:[]}",
                "{'version':1, 'entries':[]}",
                "{\"version\":1, /* comment */ \"entries\":[]}",
                "{\"version\":1,\"entries\":[]} trailing",
                "{\"version\":1,\"entries\":[]} {}")) {
            byte[] original = malformed.getBytes(StandardCharsets.UTF_8);
            Files.write(file, original);
            assertThrows(JournalException.class, dao::load, malformed);
            assertThrows(JournalException.class, () -> dao.save(entry("a", "new")), malformed);
            assertArrayEquals(original, Files.readAllBytes(file), malformed);
        }
    }

    @Test
    void reportsUnwritableDestination() throws Exception {
        Path parent = directory.resolve("file");
        Files.writeString(parent, "not a directory");
        assertThrows(JournalException.class,
                () -> new JsonJournalDataAccess(parent.resolve("journal.json"))
                        .save(entry("a", "notes")));
    }

    @Test
    void queriesInstrumentVariantsMapsHttpsAndCachesOnlySuccesses() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        AtomicReference<String> query = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            calls.incrementAndGet();
            query.set(URLDecoder.decode(exchange.getRequestURI().getRawQuery(),
                    StandardCharsets.UTF_8));
            String body = "{\"items\":[{\"id\":259315,\"sol\":1000,"
                    + "\"instrument\":\"NAV_LEFT_B\",\"mission\":\"msl\","
                    + "\"date_taken\":\"2015-05-30T16:02:29Z\","
                    + "\"url\":\"http://example.com/a.jpg\","
                    + "\"https_url\":\"https://example.com/a.jpg\"}],\"more\":true}";
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        try {
            MarsPhotoDataAccess dao = new MarsPhotoDataAccess(HttpClient.newHttpClient(),
                    URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/"));
            PhotoPage page = dao.search(1000, "NAVCAM", 0);
            assertEquals("259315", page.getPhotos().get(0).getPhotoId());
            assertEquals("https://example.com/a.jpg", page.getPhotos().get(0).getImageUrl());
            assertTrue(page.hasMore());
            assertTrue(query.get().contains("condition_1=msl:mission:eq"));
            assertTrue(query.get().contains("condition_2=1000:sol:in"));
            assertTrue(query.get().contains("NAV_LEFT_A,NAV_RIGHT_A,NAV_LEFT_B,NAV_RIGHT_B"));
            assertSame(page, dao.search(1000, "NAVCAM", 0));
            assertEquals(1, calls.get());
            dao.search(1000, "NAVCAM", 1);
            assertEquals(2, calls.get());
            assertTrue(query.get().contains("page=1"));
        }
        finally { server.stop(0); }
    }

    @Test
    void distinguishesNoPhotosFromMalformedAndHttpFailure() throws Exception {
        AtomicReference<String> body = new AtomicReference<>("{\"items\":[],\"more\":false}");
        AtomicInteger status = new AtomicInteger(200);
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            byte[] bytes = body.get().getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status.get(), bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        try {
            MarsPhotoDataAccess dao = new MarsPhotoDataAccess(HttpClient.newHttpClient(),
                    URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/"));
            assertTrue(dao.search(0, "MAST", 0).getPhotos().isEmpty());
            body.set("{\"items\":[{}],\"more\":false}");
            assertThrows(JournalException.class, () -> dao.search(1, "MAST", 0));
            body.set("{\"items\":[],\"more\":false}");
            status.set(503);
            assertThrows(JournalException.class, () -> dao.search(1, "MAST", 0));
            status.set(200);
            assertTrue(dao.search(1, "MAST", 0).getPhotos().isEmpty());
        }
        finally { server.stop(0); }
    }
}
