package com.localready.document.web;

import java.time.Instant;
import java.time.LocalDate;

import com.localready.document.Document;
import com.localready.document.DocumentStatus;
import com.localready.document.DocumentType;

/** Response bodies of the document API. */
final class DocumentResponses {

    private DocumentResponses() {
    }

    record Type(String code, String name) {

        static Type of(DocumentType type) {
            return new Type(type.code(), type.name());
        }
    }

    record Detail(Long id, String typeCode, LocalDate issueDate, LocalDate expiryDate, DocumentStatus status,
                  String filename, String contentType, long sizeBytes, String sha256, Instant uploadedAt) {

        static Detail of(Document d, LocalDate today) {
            return new Detail(d.id(), d.typeCode(), d.issueDate(), d.expiryDate(), d.statusOn(today),
                    d.originalFilename(), d.contentType(), d.sizeBytes(), d.sha256(), d.uploadedAt());
        }
    }
}
