package com.localready.document.port;

/**
 * Which documents an evaluation used. The document module asks this before a buyer or a
 * reviewer opens a file (decision 10.5). Implemented by the assessment module, which keeps
 * the document snapshot of every evaluation.
 */
public interface EvaluatedDocuments {

    /**
     * @return true if the document is in the snapshot of an assessment between this buyer
     *         organization and this supplier
     */
    boolean usedBy(long buyerOrganizationId, long supplierId, long documentId);
}
