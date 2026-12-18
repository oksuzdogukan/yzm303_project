package com.localready.document.validation;

import java.util.Arrays;
import java.util.HexFormat;
import java.util.Optional;

/** Accepted file types, recognised by their first bytes and not by the file name (FR-03). */
public enum FileType {
    PDF("application/pdf", "255044462d"),          // %PDF-
    JPG("image/jpeg", "ffd8ff"),
    PNG("image/png", "89504e470d0a1a0a");

    private final String contentType;
    private final byte[] signature;

    FileType(String contentType, String signatureHex) {
        this.contentType = contentType;
        this.signature = HexFormat.of().parseHex(signatureHex);
    }

    public String contentType() {
        return contentType;
    }

    public static Optional<FileType> detect(byte[] content) {
        return Arrays.stream(values()).filter(type -> type.matches(content)).findFirst();
    }

    private boolean matches(byte[] content) {
        return content.length >= signature.length
                && Arrays.equals(content, 0, signature.length, signature, 0, signature.length);
    }
}
