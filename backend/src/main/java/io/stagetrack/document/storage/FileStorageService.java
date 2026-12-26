package io.stagetrack.document.storage;

import java.io.IOException;
import java.util.UUID;

public interface FileStorageService {
    void put(UUID key, byte[] bytes) throws IOException;
    byte[] read(UUID key) throws IOException;
    boolean exists(UUID key) throws IOException;
    void delete(UUID key) throws IOException;
}
