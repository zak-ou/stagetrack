package io.stagetrack.document.service;

import com.fasterxml.jackson.databind.node.ObjectNode;
import io.stagetrack.common.domain.Inputs;
import io.stagetrack.document.dto.Metadata;
import io.stagetrack.document.entity.*;
import io.stagetrack.document.repository.DocumentRepository;
import io.stagetrack.document.storage.FileStorageService;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DocumentService {
    private final DocumentRepository repo;
    private final FileStorageService storage;
    private final Inputs inputs;
    private final List<FileScanner> scanners;
    private final long max;

    public DocumentService(DocumentRepository repo, FileStorageService storage, Inputs inputs,
                           List<FileScanner> scanners, @Value("${documents.max-bytes}") long max) {
        this.repo=repo;
        this.storage=storage;
        this.inputs=inputs;
        this.scanners=scanners;
        this.max=max;
    }

    @Transactional
    public Document edit(UUID user, UUID id, ObjectNode fields) {
        repo.edit(user,id,inputs.read(Metadata.class,repo.lock(user,id),fields));
        return repo.get(user,id);
    }

    @Transactional
    public Document create(UUID user, Metadata metadata, MultipartFile file, String notes) {
        UUID id=UUID.randomUUID();
        repo.create(user,id,metadata);
        save(user,id,1,file,notes);
        return repo.get(user,id);
    }

    @Transactional
    public DocumentVersion append(UUID user, UUID id, MultipartFile file, String notes) {
        Document doc=repo.lock(user,id);
        if (doc.archivedAt()!=null) throw Inputs.bad("Restaurez d’abord le document.");
        return save(user,id,doc.versionNumber()+1,file,notes);
    }

    private DocumentVersion save(UUID user, UUID id, int number, MultipartFile file, String notes) {
        if (notes!=null && notes.length()>2000) throw Inputs.bad("Notes trop longues.");
        Upload upload=Upload.validate(file,max);
        scanners.forEach(scanner -> scanner.scan(upload.bytes().clone()));
        UUID key=UUID.randomUUID();
        UUID version=UUID.randomUUID();
        try { storage.put(key,upload.bytes()); }
        catch (Exception e) { throw unavailable(); }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCompletion(int status) {
                if (status==STATUS_ROLLED_BACK) {
                    try { storage.delete(key); }
                    catch (Exception e) {
                        org.slf4j.LoggerFactory.getLogger(DocumentService.class).error("Document storage reconciliation required");
                    }
                }
            }
        });
        repo.append(user,new DocumentVersion(version,id,number,upload.name(),key,upload.mime(),
            upload.bytes().length,Upload.hash(upload.bytes()),notes,null));
        return repo.version(user,version);
    }

    public byte[] read(DocumentVersion version) {
        byte[] bytes;
        try { bytes=storage.read(version.storageKey()); }
        catch (Exception e) { throw unavailable(); }
        if (bytes.length!=version.sizeBytes() || !Upload.hash(bytes).equals(version.checksum())) throw unavailable();
        return bytes;
    }

    private static ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Stockage indisponible ou intégrité non vérifiée.");
    }
}
