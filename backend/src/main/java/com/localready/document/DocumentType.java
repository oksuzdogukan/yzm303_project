package com.localready.document;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** One entry of the document type catalog, e.g. {@code ISO_9001}. Filled by migrations. */
@Entity
@Table(name = "document_type")
public class DocumentType {

    @Id
    private String code;
    private String name;

    /** For JPA only. */
    protected DocumentType() {
    }

    public String code() { return code; }
    public String name() { return name; }
}
