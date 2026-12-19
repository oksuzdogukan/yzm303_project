package com.localready.document.validation;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** The expiry date, if there is one, must be after the issue date. */
@Component
@Order(3)
public class DatesValidator implements UploadValidator {

    @Override
    public void validate(Upload upload) {
        if (upload.issueDate() == null) {
            throw new InvalidUploadException("The issue date is required.");
        }
        if (upload.expiryDate() != null && !upload.expiryDate().isAfter(upload.issueDate())) {
            throw new InvalidUploadException("The expiry date must be after the issue date.");
        }
    }
}
