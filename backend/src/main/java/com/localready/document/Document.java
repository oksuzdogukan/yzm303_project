package com.localready.document;

import java.time.Instant;
import java.time.LocalDate;

import com.localready.document.storage.StoredFile;
import com.localready.document.validation.FileType;
import com.localready.document.validation.Upload;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * One uploaded document of a supplier. Never changed after the upload: a renewed
 * certificate is a new upload, so old assessments can still point to the old file.
 */
@Entity
@Table(name = "document")
public class Document {

    /** Same as the first expiry reminder (FR-11). */
    static final int EXPIRING_SOON_DAYS = 30;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long supplierId;
    private String typeCode;
    private LocalDate issueDate;
    private LocalDate expiryDate;       // null = does not expire
    private String originalFilename;
    private String contentType;
    private long sizeBytes;
    private String sha256;
    private String storageKey;
    private long uploadedBy;
    private Instant uploadedAt;

    /** For JPA only. */
    protected Document() {
    }

    Document(long supplierId, Upload upload, FileType fileType, StoredFile file, long uploadedBy, Instant now) {
        this.supplierId = supplierId;
        this.typeCode = upload.typeCode();
        this.issueDate = upload.issueDate();
        this.expiryDate = upload.expiryDate();
        this.originalFilename = upload.filename();
        this.contentType = fileType.contentType();
        this.sizeBytes = upload.content().length;
        this.sha256 = file.sha256();
        this.storageKey = file.key();
        this.uploadedBy = uploadedBy;
        this.uploadedAt = now;
    }

    /** A document is still valid on its expiry day, as in the rule engine (assumption A-2). */
    public DocumentStatus statusOn(LocalDate today) {
        if (expiryDate == null) {
            return DocumentStatus.VALID;
        }
        if (expiryDate.isBefore(today)) {
            return DocumentStatus.EXPIRED;
        }
        return expiryDate.isAfter(today.plusDays(EXPIRING_SOON_DAYS))
                ? DocumentStatus.VALID : DocumentStatus.EXPIRING_SOON;
    }

    public Long id() { return id; }
    public long supplierId() { return supplierId; }
    public String typeCode() { return typeCode; }
    public LocalDate issueDate() { return issueDate; }
    public LocalDate expiryDate() { return expiryDate; }
    public String originalFilename() { return originalFilename; }
    public String contentType() { return contentType; }
    public long sizeBytes() { return sizeBytes; }
    public String sha256() { return sha256; }
    public Instant uploadedAt() { return uploadedAt; }
    String storageKey() { return storageKey; }
}
