package com.localready.document.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalDiskFileStorageTest {

    @TempDir Path folder;

    @Test
    void storesLoadsAndDeletes() {
        Path root = folder.resolve("uploads");   // created on first use
        var storage = new LocalDiskFileStorage(root.toString());
        byte[] content = "abc".getBytes(StandardCharsets.US_ASCII);

        StoredFile file = storage.store(content);

        assertThat(file.sha256()).isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assertThat(storage.load(file.key())).isEqualTo(content);
        storage.delete(file.key());
        assertThat(root).isEmptyDirectory();
    }

    @Test
    void keyCannotLeaveTheFolder() {
        var storage = new LocalDiskFileStorage(folder.toString());

        assertThatThrownBy(() -> storage.load("../secret")).isInstanceOf(IllegalArgumentException.class);
    }
}
