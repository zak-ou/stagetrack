package io.stagetrack.document.storage;

import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name="documents.storage",havingValue="local",matchIfMissing=true)
public class LocalFileStorageService implements FileStorageService {
    private final Path root;

    public LocalFileStorageService(@Value("${documents.path:${user.home}/.stagetrack/documents}") Path root) throws IOException {
        this.root = Files.createDirectories(root).toRealPath();
    }

    private Path path(UUID key) { return root.resolve(key.toString()); }

    public void put(UUID key, byte[] bytes) throws IOException {
        var file = Files.createFile(path(key));
        try {
            Files.write(file,bytes,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS);
        } catch (IOException e) {
            Files.deleteIfExists(file);
            throw e;
        }
    }

    public byte[] read(UUID key) throws IOException {
        try (var in = Files.newInputStream(path(key),LinkOption.NOFOLLOW_LINKS)) {
            return in.readAllBytes();
        }
    }

    public boolean exists(UUID key) { return Files.isRegularFile(path(key),LinkOption.NOFOLLOW_LINKS); }
    public void delete(UUID key) throws IOException { Files.deleteIfExists(path(key)); }
}
