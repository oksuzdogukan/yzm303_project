package com.localready.document;

/** Mapped to 404. */
public class DocumentNotFoundException extends RuntimeException {

    public DocumentNotFoundException(long id) {
        super("Document " + id + " not found");
    }
}
