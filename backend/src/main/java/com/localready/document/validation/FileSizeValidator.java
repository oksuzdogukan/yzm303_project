package com.localready.document.validation;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Not empty and at most 10 MB (FR-03). */
@Component
@Order(1)
public class FileSizeValidator implements UploadValidator {

    public static final int MAX_BYTES = 10 * 1024 * 1024;
    public static final String TOO_LARGE = "The file is too large. The maximum size is 10 MB.";

    @Override
    public void validate(Upload upload) {
        if (upload.content().length == 0) {
            throw new InvalidUploadException("The file is empty.");
        }
        if (upload.content().length > MAX_BYTES) {
            throw new InvalidUploadException(TOO_LARGE);
        }
    }
}
