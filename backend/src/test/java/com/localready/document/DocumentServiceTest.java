package com.localready.document;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.localready.document.storage.FileStorage;
import com.localready.document.storage.StoredFile;
import com.localready.document.validation.FileType;
import com.localready.document.validation.InvalidUploadException;
import com.localready.document.validation.Upload;
import com.localready.document.validation.UploadValidator;

class DocumentServiceTest {

    private static final Upload UPLOAD = new Upload("ISO_9001", LocalDate.of(2026, 1, 1), null, "iso.pdf",
            "%PDF-1.7".getBytes(StandardCharsets.US_ASCII));

    private final FileStorage storage = mock(FileStorage.class);
    private final DocumentRepository documents = mock(DocumentRepository.class);

    private DocumentService service(UploadValidator... validators) {
        return new DocumentService(List.of(validators), storage, documents,
                mock(DocumentTypeRepository.class), Clock.systemUTC());
    }

    @Test
    void rejectedUploadIsNotStored() {
        UploadValidator reject = upload -> {
            throw new InvalidUploadException("no");
        };

        assertThatThrownBy(() -> service(reject).upload(10L, UPLOAD, 1L)).isInstanceOf(InvalidUploadException.class);
        verifyNoInteractions(storage, documents);
    }

    @Test
    void fileIsRemovedWhenTheRowCannotBeSaved() {
        var failure = new IllegalStateException("database down");
        when(storage.store(any())).thenReturn(new StoredFile("key", "hash"));
        when(documents.save(any())).thenThrow(failure);

        assertThatThrownBy(() -> service().upload(10L, UPLOAD, 1L)).isSameAs(failure);
        verify(storage).delete("key");
    }

    @Test
    void currentDocumentsAreTheNewestUploadOfEachType() {
        Document newIso = document(3L, "ISO_9001");
        Document tax = document(2L, "TAX_CERTIFICATE");
        Document oldIso = document(1L, "ISO_9001");
        when(documents.findBySupplierIdOrderByIdDesc(10L)).thenReturn(List.of(newIso, tax, oldIso));

        assertThat(service().currentOf(10L)).containsExactly(newIso, tax);
    }

    private static Document document(long id, String type) {
        Upload upload = new Upload(type, LocalDate.of(2026, 1, 1), null, "doc.pdf", UPLOAD.content());
        Document document = new Document(10L, upload, FileType.PDF, new StoredFile("key-" + id, "hash"), 1L,
                Instant.parse("2026-01-01T00:00:00Z"));
        ReflectionTestUtils.setField(document, "id", id);
        return document;
    }
}
