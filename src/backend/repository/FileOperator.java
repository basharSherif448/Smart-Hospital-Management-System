package backend.repository;

import backend.util.ValidationHelper;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Single-threaded UTF-8 CSV file persistence helper.
 * Uses atomic temp-file replacement for saveAll to prevent data corruption on write failure.
 */
public class FileOperator<T> {
    private final String filePath;

    public FileOperator(String filePath) {
        if (!ValidationHelper.isValidString(filePath)) {
            throw new IllegalArgumentException("File path cannot be empty.");
        }
        this.filePath = filePath.trim();
        ensureFileExists();
    }

    public static void ensureDirectoryExists(String path) {
        File file = new File(path);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new RuntimeException("Failed to create directory: " + parent.getAbsolutePath());
        }
    }

    private void ensureFileExists() {
        try {
            ensureDirectoryExists(filePath);
            File file = new File(filePath);
            if (!file.exists() && !file.createNewFile()) {
                throw new RuntimeException("Failed to create file: " + filePath);
            }
        } catch (IOException e) {
            throw new RuntimeException("Error initializing storage file: " + filePath, e);
        }
    }

    public String getFileName() {
        return new File(filePath).getName();
    }

    public String getFilePath() {
        return filePath;
    }

    public List<String> load() {
        ensureFileExists();
        File file = new File(filePath);
        try {
            return new ArrayList<>(Files.readAllLines(file.toPath(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new RuntimeException("Failed to read storage file '" + file.getName() + "': " + e.getMessage(), e);
        }
    }

    public void save(T item) {
        if (item == null) {
            throw new IllegalArgumentException("Cannot save a null item.");
        }
        ensureFileExists();
        File file = new File(filePath);
        boolean needsLeadingNewline = false;
        if (file.length() > 0) {
            try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
                raf.seek(file.length() - 1);
                int lastByte = raf.read();
                needsLeadingNewline = (lastByte != '\n' && lastByte != '\r');
            } catch (IOException ignored) {
                // Fall back to standard append
            }
        }
        try (BufferedWriter writer = Files.newBufferedWriter(
                file.toPath(), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            if (needsLeadingNewline) {
                writer.newLine();
            }
            writer.write(item.toString());
            writer.newLine();
        } catch (IOException e) {
            throw new RuntimeException("Failed to append record to: " + filePath, e);
        }
    }

    public void saveAll(List<T> items) {
        if (items == null) {
            throw new IllegalArgumentException("Items list cannot be null.");
        }
        ensureFileExists();
        File targetFile = new File(filePath);
        File tempFile = new File(filePath + ".tmp");

        try (BufferedWriter writer = Files.newBufferedWriter(
                tempFile.toPath(), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            for (T item : items) {
                if (item != null) {
                    writer.write(item.toString());
                    writer.newLine();
                }
            }
        } catch (IOException e) {
            if (tempFile.exists()) {
                tempFile.delete();
            }
            throw new RuntimeException("Failed to write temporary storage file: " + tempFile.getPath(), e);
        }

        try {
            Files.move(tempFile.toPath(), targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            if (tempFile.exists()) {
                tempFile.delete();
            }
            throw new RuntimeException("Failed to commit storage file update: " + filePath, e);
        }
    }
}
