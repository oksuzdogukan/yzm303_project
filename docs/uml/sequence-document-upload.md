# Sequence: document upload and validation

> **Status: design.** The document module (Tunahan) is not merged yet. This follows the guide (sections 4 and 14). **Tunahan: please correct the class names when your code lands.**

Requirements: FR-03 (PDF/JPG/PNG only, at most 10 MB, with type, issue and expiry dates), FR-04 (status worked out automatically), NFR-01/02 (only the owner, validated on the server).

```mermaid
sequenceDiagram
    autonumber
    actor S as Supplier (React UI)
    participant C as DocumentController
    participant U as CurrentUserProvider
    participant DS as DocumentService
    participant V as UploadValidator chain
    participant FS as FileStorage «interface»<br/>LocalDiskFileStorage
    participant DR as DocumentRepository

    S->>C: POST /api/documents (multipart: file, typeCode, issueDate, expiryDate)
    C->>U: current()
    Note over C: supplier only; organizationId comes from the login, never from the form
    C->>DS: upload(supplierId, file, metadata)
    DS->>V: validate(file, metadata)
    V->>V: FileSizeValidator (≤ 10 MB)
    V->>V: FileTypeValidator (magic bytes: PDF / JPG / PNG, not the extension)
    V->>V: DatesValidator (expiry after issue)
    alt any rule fails
        V-->>DS: ValidationException
        DS-->>C: error
        C-->>S: 400 + reason (TC-15)
    else valid
        DS->>DS: sha256(file)
        DS->>FS: store(bytes) under a random UUID name, outside the web root
        FS-->>DS: storage key
        DS->>DR: save(Document)
        DS-->>C: document
        C-->>S: 201 Created
    end
```

## Notes

- **SRP + OCP:** each validation rule is its own class; a new rule is a new class in the chain.
- **DIP:** `DocumentService` knows only the `FileStorage` interface; tests use an in-memory implementation.
- **The digest matters to assessments:** `SupplierFactsProvider` passes `sha256` on, and every assessment keeps it in its document snapshot, so a past decision can prove which file it was based on.
- **Download:** files are served only through an endpoint that checks ownership (TC-16: supplier A asking for supplier B's file gets 403).
