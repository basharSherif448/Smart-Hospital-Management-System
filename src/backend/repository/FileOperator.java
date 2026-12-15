package backend.repository;

import backend.util.ValidationHelper;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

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

    public synchronized List<String> load() {
        ensureFileExists();
        List<String> lines = new ArrayList<>();
        File file = new File(filePath);

        try (Scanner scanner = new Scanner(file, "UTF-8")) {
            while (scanner.hasNextLine()) {
                lines.add(scanner.nextLine());
            }
        } catch (FileNotFoundException e) {
            throw new RuntimeException("Storage file not found: " + filePath, e);
        }
        return lines;
    }

    public synchronized void save(T item) {
        if (item == null) {
            throw new IllegalArgumentException("Cannot save a null item.");
        }
        ensureFileExists();
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath, true))) {
            writer.write(item.toString());
            writer.newLine();
        } catch (IOException e) {
            throw new RuntimeException("Failed to append record to: " + filePath, e);
        }
    }

    public synchronized void saveAll(List<T> items) {
        if (items == null) {
            throw new IllegalArgumentException("Items list cannot be null.");
        }
        ensureFileExists();
        File targetFile = new File(filePath);
        File tempFile = new File(filePath + ".tmp");

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(tempFile, false))) {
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