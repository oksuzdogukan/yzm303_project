package com.localready.document.storage;

/** Where uploaded files are kept. DocumentService knows only this interface (DIP). */
public interface FileStorage {

    StoredFile store(byte[] content);

    byte[] load(String key);

    /** Does nothing if the file does not exist. */
    void delete(String key);
}
