package com.localready.document;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.localready.document.storage.FileStorage;
import com.localready.document.storage.StoredFile;
import com.localready.document.validation.FileType;
import com.localready.document.validation.Upload;
import com.localready.document.validation.UploadValidator;

/** Uploads, lists and reads supplier documents. Access rules are checked by the caller. */
@Service
public class DocumentService {

    private final List<UploadValidator> validators;
    private final FileStorage storage;
    private final DocumentRepository documents;
    private final DocumentTypeRepository types;
    private final Clock clock;

    /** @param validators every {@link UploadValidator} bean, in {@code @Order}; a new rule is a new class */
    public DocumentService(List<UploadValidator> validators, FileStorage storage,
                           DocumentRepository documents, DocumentTypeRepository types, Clock clock) {
        this.validators = List.copyOf(validators);
        this.storage = storage;
        this.documents = documents;
        this.types = types;
        this.clock = clock;
    }

    /**
     * Not transactional on purpose: the file system cannot take part in a database
     * transaction, so the file is removed by hand if the row cannot be saved.
     *
     * @throws com.localready.document.validation.InvalidUploadException if any rule fails
     */
    public Document upload(long supplierId, Upload upload, long userId) {
        validators.forEach(v -> v.validate(upload));
        FileType fileType = FileType.detect(upload.content()).orElseThrow();   // checked by FileTypeValidator

        StoredFile file = storage.store(upload.content());
        try {
            return documents.save(new Document(supplierId, upload, fileType, file, userId, clock.instant()));
        } catch (RuntimeException e) {
            try {
                storage.delete(file.key());
            } catch (RuntimeException cleanup) {
                e.addSuppressed(cleanup);
            }
            throw e;
        }
    }

    public Document get(long id) {
        return documents.findById(id).orElseThrow(() -> new DocumentNotFoundException(id));
    }

    /** Newest first. */
    public List<Document> ofSupplier(long supplierId) {
        return documents.findBySupplierIdOrderByIdDesc(supplierId);
    }

    /**
     * The supplier's current documents: the newest upload of each document type, newest first.
     * An older upload of the same type is history (it may still be the copy an old assessment used).
     */
    public List<Document> currentOf(long supplierId) {
        Set<String> seenTypes = new HashSet<>();
        return ofSupplier(supplierId).stream()
                .filter(document -> seenTypes.add(document.typeCode()))
                .toList();
    }

    /** Current documents (see {@link #currentOf}) that expire between the two days, both included. */
    public List<Document> currentExpiringBetween(LocalDate from, LocalDate to) {
        return documents.findByExpiryDateBetweenOrderByIdAsc(from, to).stream()
                .filter(this::isCurrent)
                .toList();
    }

    /** Suppliers with at least one document that expired before this day (current or not). */
    public List<Long> suppliersWithExpiryBefore(LocalDate day) {
        return documents.suppliersWithExpiryBefore(day);
    }

    private boolean isCurrent(Document document) {
        return currentOf(document.supplierId()).stream()
                .anyMatch(current -> current.id().equals(document.id()));
    }

    public byte[] contentOf(Document document) {
        return storage.load(document.storageKey());
    }

    public List<DocumentType> types() {
        return types.findAllByOrderByNameAsc();
    }
}
