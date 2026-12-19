package com.localready.document.validation;

/** One rule for uploads. To add a rule, add a Spring bean; DocumentService does not change (OCP). */
public interface UploadValidator {

    /** @throws InvalidUploadException if the upload breaks this rule; the message is shown to the user */
    void validate(Upload upload);
}
