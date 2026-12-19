package com.localready.document.validation;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** The content must really be a PDF, JPG or PNG, so a renamed .exe is rejected. */
@Component
@Order(2)
public class FileTypeValidator implements UploadValidator {

    @Override
    public void validate(Upload upload) {
        if (FileType.detect(upload.content()).isEmpty()) {
            throw new InvalidUploadException("The file is not a valid PDF, JPG or PNG.");
        }
    }
}
