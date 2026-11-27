package com.example.recorder;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.stream.Stream;

/** Active when app.storage=local (default). Saves to the local disk, handy for testing. */
@Service
@ConditionalOnProperty(name = "app.storage", havingValue = "local", matchIfMissing = true)
public class LocalRecordingStorageService implements RecordingStorageService {

    private final Path root;

    public LocalRecordingStorageService(@Value("${app.local-dir}") String dir) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
    }

    @Override
    public void saveChunk(String id, int index, byte[] data) {
        try {
            Path dir = root.resolve("tmp").resolve(id);
            Files.createDirectories(dir);
            Files.write(dir.resolve(String.format("%06d", index)), data);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public String complete(String id) {
        Path dir = root.resolve("tmp").resolve(id);
        if (!Files.isDirectory(dir)) {
            throw new IllegalStateException("No chunks uploaded for " + id);
        }
        Path target = root.resolve(id + ".webm");
        try (Stream<Path> files = Files.list(dir)) {
            List<Path> chunks = files.sorted().toList();
            try (OutputStream out = Files.newOutputStream(target,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
                for (Path c : chunks) {
                    Files.copy(c, out);
                }
            }
            for (Path c : chunks) {
                Files.delete(c);
            }
            Files.delete(dir);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return target.toString();
    }
}
