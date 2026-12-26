package io.stagetrack;

import io.stagetrack.document.storage.*;
import java.util.UUID;
import java.net.URI;
import java.nio.file.Path;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import static org.assertj.core.api.Assertions.*;

class StorageTests {
    void contract(FileStorageService storage) throws Exception {
        UUID id=UUID.randomUUID();
        byte[] data={1,2,3};
        assertThat(storage.exists(id)).isFalse();
        storage.put(id,data);
        try {
            assertThat(storage.exists(id)).isTrue();
            assertThatThrownBy(()->storage.put(id,new byte[]{4})).isInstanceOf(Exception.class);
            assertThat(storage.read(id)).isEqualTo(data);
        } finally { storage.delete(id); }
        assertThat(storage.exists(id)).isFalse();
    }

    @Test void local(@TempDir Path root) throws Exception {
        contract(new LocalFileStorageService(root));
    }

    @Test @EnabledIfEnvironmentVariable(named="TEST_S3_ENDPOINT",matches=".+")
    void s3() throws Exception {
        try(var client=new S3FileStorageService(URI.create(System.getenv("TEST_S3_ENDPOINT")),
                System.getenv("TEST_S3_BUCKET"),"us-east-1",System.getenv("TEST_S3_ACCESS"),System.getenv("TEST_S3_SECRET"))) {
            contract(client);
        }
    }
}
