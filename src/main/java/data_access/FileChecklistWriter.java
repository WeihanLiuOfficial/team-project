package data_access;

import use_case.export_checklist.ChecklistExportException;
import use_case.export_checklist.ChecklistFileWriterInterface;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

/**
 * Local filesystem implementation of {@link ChecklistFileWriterInterface}.
 */
public final class FileChecklistWriter implements ChecklistFileWriterInterface {

    @Override
    public void writeText(String destinationPath, String content) throws ChecklistExportException {
        if (destinationPath == null || destinationPath.trim().isEmpty()) {
            throw new ChecklistExportException("Destination path must not be blank.");
        }
        if (content == null) {
            throw new ChecklistExportException("Checklist content must not be null.");
        }
        try {
            Path targetPath = Path.of(destinationPath.trim()).toAbsolutePath();
            Path parent = targetPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(targetPath, content, StandardCharsets.UTF_8);
        } catch (IOException | InvalidPathException exception) {
            throw new ChecklistExportException(
                    "Unable to write checklist to " + destinationPath, exception);
        }
    }
}
