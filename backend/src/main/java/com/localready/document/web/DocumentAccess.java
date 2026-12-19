package com.localready.document.web;

import org.springframework.stereotype.Component;

import com.localready.document.Document;
import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.ForbiddenException;
import com.localready.shared.security.UserRole;

/**
 * Who may do what with a document (NFR-01):
 * <ul>
 *   <li>Supplier: uploads, lists and downloads only their own company's documents.</li>
 *   <li>Admin: reads every document.</li>
 *   <li>Buyer and reviewer: no access yet; the team has to decide which suppliers' files they may open.</li>
 * </ul>
 */
@Component
public class DocumentAccess {

    public void requireSupplier(CurrentUser user) {
        if (!user.is(UserRole.SUPPLIER)) {
            throw new ForbiddenException("Only SUPPLIER users may do this");
        }
    }

    public void requireCanView(CurrentUser user, Document document) {
        boolean owner = user.is(UserRole.SUPPLIER) && user.belongsTo(document.supplierId());
        if (!owner && !user.is(UserRole.ADMIN)) {
            throw new ForbiddenException("Not your company's document");
        }
    }
}
