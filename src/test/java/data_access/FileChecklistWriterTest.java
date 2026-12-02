package data_access;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.export_checklist.ChecklistExportException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FileChecklistWriterTest {

    @Test
    void writesChecklistContentCreatingParentDirectories(@TempDir Path tempDir)
            throws IOException, ChecklistExportException {
        Path destination = tempDir.resolve("exports").resolve("tonight.md");
        FileChecklistWriter writer = new FileChecklistWriter();

        writer.writeText(destination.toString(), "# Checklist\n- M31\n");

        assertEquals("# Checklist\n- M31\n", Files.readString(destination, StandardCharsets.UTF_8));
    }

    @Test
    void rejectsBlankPathNullContentOrUnwritableDirectory(@TempDir Path tempDir) {
        FileChecklistWriter writer = new FileChecklistWriter();

        assertThrows(ChecklistExportException.class, () -> writer.writeText(null, "content"));
        assertThrows(ChecklistExportException.class, () -> writer.writeText("  ", "content"));
        assertThrows(ChecklistExportException.class,
                () -> writer.writeText(tempDir.resolve("a.csv").toString(), null));
        assertThrows(ChecklistExportException.class,
                () -> writer.writeText(tempDir.toString(), "cannot write over directory"));
    }
}
