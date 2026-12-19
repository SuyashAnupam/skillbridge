package com.skillbridge.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JavaType;
import com.skillbridge.exceptions.StorageException;
import com.skillbridge.util.JsonUtil;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads and writes JSON files inside the data directory.
 *
 * Every entity type has its own file (students.json, requests.json, ...), so saving one kind
 * of record never rewrites unrelated records. Writes go to a temporary file first and are then
 * moved over the real file, so a crash mid-write cannot leave a half-written data file.
 */
public class FileStorageManager {

    private final Path dataDirectory;

    public FileStorageManager(Path dataDirectory) {
        this.dataDirectory = dataDirectory;
        try {
            Files.createDirectories(dataDirectory);
        } catch (IOException e) {
            throw new StorageException("Cannot create data directory " + dataDirectory.toAbsolutePath(), e);
        }
    }

    public Path getDataDirectory() {
        return dataDirectory;
    }

    /** Loads a list of objects. A missing file is created empty and an empty list is returned. */
    public synchronized <T> List<T> readList(String fileName, Class<T> type) {
        Path file = dataDirectory.resolve(fileName);
        if (!Files.exists(file)) {
            writeList(fileName, new ArrayList<>());
            return new ArrayList<>();
        }
        try {
            if (Files.size(file) == 0) {
                return new ArrayList<>();
            }
            JavaType listType = JsonUtil.MAPPER.getTypeFactory().constructCollectionType(List.class, type);
            List<T> items = JsonUtil.MAPPER.readValue(file.toFile(), listType);
            return items == null ? new ArrayList<>() : items;
        } catch (JsonProcessingException e) {
            throw new StorageException("Data file '" + file.toAbsolutePath() + "' is corrupt and could not be read ("
                    + e.getOriginalMessage() + "). Fix the file, or delete it to start with empty data.", e);
        } catch (IOException e) {
            throw new StorageException("Could not read data file '" + file.toAbsolutePath() + "'.", e);
        }
    }

    /** Saves a list of objects atomically (write temp file, then move). */
    public synchronized void writeList(String fileName, List<?> items) {
        Path file = dataDirectory.resolve(fileName);
        Path temp = dataDirectory.resolve(fileName + ".tmp");
        try {
            JsonUtil.MAPPER.writeValue(temp.toFile(), items);
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new StorageException("Could not save data file '" + file.toAbsolutePath() + "'.", e);
        } finally {
            try {
                Files.deleteIfExists(temp); // clean up if the move did not happen
            } catch (IOException ignored) {
                // nothing more we can do; the next successful write overwrites it
            }
        }
    }
}
