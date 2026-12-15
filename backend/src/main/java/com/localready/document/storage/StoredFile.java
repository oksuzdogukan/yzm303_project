package com.localready.document.storage;

/**
 * @param key    where to find the file again in {@link FileStorage}
 * @param sha256 digest of the content, lower-case hex
 */
public record StoredFile(String key, String sha256) {
}
