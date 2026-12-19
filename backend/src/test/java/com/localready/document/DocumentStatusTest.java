package com.localready.document;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.localready.document.storage.StoredFile;
import com.localready.document.validation.FileType;
import com.localready.document.validation.Upload;

class DocumentStatusTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 15);

    @ParameterizedTest(name = "{0} days left: {1}")
    @CsvSource({"-1, EXPIRED", "0, EXPIRING_SOON", "30, EXPIRING_SOON", "31, VALID", ", VALID"})
    void statusFollowsTheExpiryDate(Integer daysLeft, DocumentStatus expected) {
        LocalDate expiry = daysLeft == null ? null : TODAY.plusDays(daysLeft);
        var upload = new Upload("ISO_9001", TODAY.minusYears(1), expiry, "iso.pdf", new byte[0]);
        var document = new Document(10L, upload, FileType.PDF, new StoredFile("key", "hash"), 1L, Instant.EPOCH);

        assertThat(document.statusOn(TODAY)).isEqualTo(expected);
    }
}
