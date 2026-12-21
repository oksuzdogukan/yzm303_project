package com.localready.document.web;

import org.springframework.stereotype.Component;

import com.localready.document.Document;
import com.localready.document.port.EvaluatedDocuments;
import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.ForbiddenException;
import com.localready.shared.security.UserRole;

/**
 * Who may do what with a document (NFR-01):
 * <ul>
 *   <li>Supplier: uploads, lists and downloads only their own company's documents.</li>
 *   <li>Admin: reads every document.</li>
 *   <li>Buyer and reviewer: read only the documents in the snapshot of an assessment at their
 *       own company, so they can check the file behind a result.</li>
 * </ul>
 */
@Component
public class DocumentAccess {

    private final EvaluatedDocuments evaluatedDocuments;

    public DocumentAccess(EvaluatedDocuments evaluatedDocuments) {
        this.evaluatedDocuments = evaluatedDocuments;
    }

    public void requireSupplier(CurrentUser user) {
        if (!user.is(UserRole.SUPPLIER)) {
            throw new ForbiddenException("Only SUPPLIER users may do this");
        }
    }

    public void requireCanView(CurrentUser user, Document document) {
        boolean allowed = switch (user.role()) {
            case ADMIN -> true;
            case SUPPLIER -> user.belongsTo(document.supplierId());
            case BUYER, REVIEWER ->
                    evaluatedDocuments.usedBy(user.organizationId(), document.supplierId(), document.id());
        };
        if (!allowed) {
            throw new ForbiddenException("You may not open this document");
        }
    }
}
