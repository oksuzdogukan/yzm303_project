package com.localready.document.storage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Keeps files in one folder outside the web root, under random names. The name the user
 * gave is never used as a path, so it cannot escape the folder or overwrite a file.
 */
@Component
public class LocalDiskFileStorage implements FileStorage {

    private final Path root;

    public LocalDiskFileStorage(@Value("${app.storage.root}") String root) {
        this.root = Path.of(root).toAbsolutePath().normalize();
    }

    @Override
    public StoredFile store(byte[] content) {
        String key = UUID.randomUUID().toString();
        try {
            Files.createDirectories(root);
            Files.write(pathOf(key), content);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not store the file", e);
        }
        return new StoredFile(key, sha256(content));
    }

    @Override
    public byte[] load(String key) {
        try {
            return Files.readAllBytes(pathOf(key));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read stored file " + key, e);
        }
    }

    @Override
    public void delete(String key) {
        try {
            Files.deleteIfExists(pathOf(key));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not delete stored file " + key, e);
        }
    }

    /** Keys are always UUIDs; anything else (e.g. "../x") is rejected here. */
    private Path pathOf(String key) {
        return root.resolve(UUID.fromString(key).toString());
    }

    private static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);   // every JDK has SHA-256
        }
    }
}
