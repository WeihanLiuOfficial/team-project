package data_access;

import entity.ObservationTarget;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.plan_session.TargetCatalogException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessierCatalogCsvGatewayTest {

    @Test
    void loadsBundledMessierCatalogWithExpectedReferenceObjects() throws TargetCatalogException {
        MessierCatalogCsvGateway gateway = new MessierCatalogCsvGateway();

        List<ObservationTarget> targets = gateway.loadTargets();

        assertTrue(targets.size() >= 40);
        Map<String, ObservationTarget> byId = targets.stream()
                .collect(Collectors.toMap(ObservationTarget::getTargetId, Function.identity()));

        ObservationTarget m31 = byId.get("M31");
        assertNotNull(m31);
        assertEquals("Andromeda Galaxy", m31.getName());
        assertEquals(0.7122, m31.getRightAscensionHours(), 0.0001);
        assertEquals(41.27, m31.getDeclinationDeg(), 0.01);
        assertEquals(3.44, m31.getApparentMagnitude(), 0.01);
        assertEquals(10680.0, m31.getAngularSizeArcsec(), 0.1);

        assertNotNull(byId.get("M57"));
        assertNotNull(byId.get("M13"));
        assertNotNull(byId.get("M76"));
        assertNotNull(byId.get("M42"));
        assertThrows(UnsupportedOperationException.class, () -> targets.add(m31));
    }

    @Test
    void skipsMalformedRowsAndCommentsInCustomCsvFile(@TempDir Path tempDir)
            throws IOException, TargetCatalogException {
        Path csvFile = tempDir.resolve("custom_catalog.csv");
        String content = ""
                + "# Messier test catalog\n"
                + "target_id,name,object_type,ra_hours,dec_deg,apparent_magnitude,angular_size_arcsec\n"
                + "\n"
                + "M31,Andromeda Galaxy,Galaxy,0.7122,41.27,3.44,10680.0\n"
                + "BAD_COLS,OnlyThree,Galaxy\n"
                + "BAD_NUM,Broken,Galaxy,notanumber,41.27,3.44,100.0\n"
                + "BAD_RA,OutOfRange,Galaxy,25.0,41.27,3.44,100.0\n"
                + "BAD_SIZE,ZeroSize,Galaxy,1.0,10.0,5.0,0.0\n"
                + "M57,Ring Nebula,Planetary Nebula,18.8931,33.03,8.80,86.0\n";
        Files.writeString(csvFile, content, StandardCharsets.UTF_8);

        MessierCatalogCsvGateway gateway = new MessierCatalogCsvGateway(csvFile);
        List<ObservationTarget> targets = gateway.loadTargets();

        assertEquals(2, targets.size());
        assertEquals("M31", targets.get(0).getTargetId());
        assertEquals("M57", targets.get(1).getTargetId());
    }

    @Test
    void acceptsHeaderlessCsvFile(@TempDir Path tempDir)
            throws IOException, TargetCatalogException {
        Path csvFile = tempDir.resolve("no_header.csv");
        Files.writeString(csvFile,
                "M13,Hercules Cluster,Globular Cluster,16.6947,36.46,5.80,1200.0\n",
                StandardCharsets.UTF_8);

        MessierCatalogCsvGateway gateway = new MessierCatalogCsvGateway(csvFile);
        List<ObservationTarget> targets = gateway.loadTargets();

        assertEquals(1, targets.size());
        assertEquals("M13", targets.get(0).getTargetId());
    }

    @Test
    void throwsOnMissingResourceMissingFileOrEmptyCatalog(@TempDir Path tempDir)
            throws IOException {
        assertThrows(IllegalArgumentException.class, () -> new MessierCatalogCsvGateway("   "));
        assertThrows(IllegalArgumentException.class, () -> new MessierCatalogCsvGateway((String) null));

        MessierCatalogCsvGateway missingResource =
                new MessierCatalogCsvGateway("/catalog/does_not_exist.csv");
        assertThrows(TargetCatalogException.class, missingResource::loadTargets);

        MessierCatalogCsvGateway missingFile =
                new MessierCatalogCsvGateway(tempDir.resolve("missing.csv"));
        assertThrows(TargetCatalogException.class, missingFile::loadTargets);

        Path headerOnly = tempDir.resolve("empty.csv");
        Files.writeString(headerOnly,
                "target_id,name,object_type,ra_hours,dec_deg,apparent_magnitude,angular_size_arcsec\n",
                StandardCharsets.UTF_8);
        MessierCatalogCsvGateway emptyGateway = new MessierCatalogCsvGateway(headerOnly);
        assertThrows(TargetCatalogException.class, emptyGateway::loadTargets);
    }
}
