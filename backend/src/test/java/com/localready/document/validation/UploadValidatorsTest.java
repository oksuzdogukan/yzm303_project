package com.localready.document.validation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.HexFormat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class UploadValidatorsTest {

    private static final LocalDate ISSUED = LocalDate.of(2026, 1, 1);

    private static Upload content(byte[] content) {
        return new Upload("ISO_9001", ISSUED, null, "file.pdf", content);
    }

    private static Upload dates(LocalDate issued, LocalDate expires) {
        return new Upload("ISO_9001", issued, expires, "file.pdf", new byte[1]);
    }

    @Test
    void exactlyTenMegabytesIsAccepted() {
        var validator = new FileSizeValidator();

        assertThatCode(() -> validator.validate(content(new byte[FileSizeValidator.MAX_BYTES])))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> validator.validate(content(new byte[FileSizeValidator.MAX_BYTES + 1])))
                .isInstanceOf(InvalidUploadException.class).hasMessageContaining("10 MB");
        assertThatThrownBy(() -> validator.validate(content(new byte[0])))
                .isInstanceOf(InvalidUploadException.class).hasMessageContaining("empty");
    }

    @ParameterizedTest
    @CsvSource({"255044462d312e37, PDF", "ffd8ffe000104a46, JPG", "89504e470d0a1a0a00, PNG"})
    void typeIsDetectedFromTheContent(String hex, FileType expected) {
        assertThat(FileType.detect(HexFormat.of().parseHex(hex))).contains(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"4d5a9000", "25", "3c68746d6c3e"})   // exe, cut-off PDF, html
    void otherContentIsRejected(String hex) {
        assertThatThrownBy(() -> new FileTypeValidator().validate(content(HexFormat.of().parseHex(hex))))
                .isInstanceOf(InvalidUploadException.class);
    }

    @Test
    void expiryMustBeAfterIssue() {
        var validator = new DatesValidator();

        assertThatCode(() -> validator.validate(dates(ISSUED, ISSUED.plusDays(1)))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validate(dates(ISSUED, null))).doesNotThrowAnyException();
        assertThatThrownBy(() -> validator.validate(dates(ISSUED, ISSUED))).isInstanceOf(InvalidUploadException.class);
        assertThatThrownBy(() -> validator.validate(dates(null, ISSUED))).isInstanceOf(InvalidUploadException.class);
    }

    @ParameterizedTest
    @CsvSource({"C:\\Users\\me\\iso.pdf, iso.pdf", "../../etc/passwd, passwd", "'', document", ", document"})
    void filenameKeepsOnlyTheLastPart(String raw, String expected) {
        assertThat(new Upload("ISO_9001", ISSUED, null, raw, new byte[1]).filename()).isEqualTo(expected);
    }
}
