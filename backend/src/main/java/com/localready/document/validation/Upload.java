package com.localready.document.validation;

import java.time.LocalDate;

/**
 * What the supplier sent, before any check.
 *
 * @param filename   the name on the user's computer, only for display
 * @param expiryDate {@code null} if the document does not expire
 */
public record Upload(String typeCode, LocalDate issueDate, LocalDate expiryDate, String filename, byte[] content) {

    private static final int MAX_FILENAME = 255;

    public Upload {
        filename = cleanFilename(filename);
    }

    /** Some browsers send a full path; keep only the last part, without control characters. */
    private static String cleanFilename(String raw) {
        String name = raw == null ? "" : raw.substring(Math.max(raw.lastIndexOf('/'), raw.lastIndexOf('\\')) + 1);
        name = name.replaceAll("\\p{Cntrl}", "").strip();
        if (name.isEmpty()) {
            return "document";
        }
        return name.length() <= MAX_FILENAME ? name : name.substring(name.length() - MAX_FILENAME);
    }
}
