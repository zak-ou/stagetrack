package io.stagetrack.document.mapper;

import io.stagetrack.document.entity.DocumentVersion;
import java.nio.charset.StandardCharsets;
import org.springframework.http.*;

public final class FileResponse {
    private FileResponse() {}

    public static ResponseEntity<byte[]> of(DocumentVersion version, byte[] bytes, boolean preview) {
        var disposition=preview?ContentDisposition.inline():ContentDisposition.attachment();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
            .contentType(MediaType.parseMediaType(version.mimeType()))
            .header(HttpHeaders.CONTENT_DISPOSITION,disposition.filename(version.originalFileName(),StandardCharsets.UTF_8).build().toString())
            .header("X-Content-Type-Options","nosniff").body(bytes);
    }
}
