package com.localready.document.validation;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.localready.document.DocumentTypeRepository;

/** The type must be in the catalog. */
@Component
@Order(4)
public class DocumentTypeValidator implements UploadValidator {

    private final DocumentTypeRepository types;

    public DocumentTypeValidator(DocumentTypeRepository types) {
        this.types = types;
    }

    @Override
    public void validate(Upload upload) {
        if (!types.existsById(upload.typeCode())) {
            throw new InvalidUploadException("Unknown document type: " + upload.typeCode());
        }
    }
}
