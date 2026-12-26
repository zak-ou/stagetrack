package io.stagetrack.document.service;

// Scanners must throw on detection or failure, before persistence.
public interface FileScanner {
    void scan(byte[] content);
}
