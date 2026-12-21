package com.localready.document.web;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.localready.document.Document;
import com.localready.document.port.EvaluatedDocuments;
import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.ForbiddenException;
import com.localready.shared.security.UserRole;

/**
 * The access rules without Spring or a database: the assessment module is replaced by a lambda,
 * which the port {@link EvaluatedDocuments} makes possible (DIP).
 */
class DocumentAccessTest {

    private static final long SUPPLIER = 10L;
    private static final long BUYER = 30L;
    private static final long DOCUMENT = 5L;

    /** Only buyer 30 has evaluated document 5 of supplier 10. */
    private final DocumentAccess access = new DocumentAccess(
            (buyer, supplier, document) -> buyer == BUYER && supplier == SUPPLIER && document == DOCUMENT);

    private final Document document = mock(Document.class);

    DocumentAccessTest() {
        when(document.supplierId()).thenReturn(SUPPLIER);
        when(document.id()).thenReturn(DOCUMENT);
    }

    @Test
    void ownerAndAdminMayOpen() {
        assertAllowed(new CurrentUser(1L, UserRole.SUPPLIER, SUPPLIER));
        assertAllowed(new CurrentUser(2L, UserRole.ADMIN, null));
    }

    @Test
    @DisplayName("The buyer side may open a document its own evaluation used")
    void buyerSideOfTheEvaluationMayOpen() {
        assertAllowed(new CurrentUser(3L, UserRole.REVIEWER, BUYER));
        assertAllowed(new CurrentUser(4L, UserRole.BUYER, BUYER));
    }

    @Test
    void everyoneElseIsRefused() {
        assertRefused(new CurrentUser(5L, UserRole.SUPPLIER, 11L));    // another supplier
        assertRefused(new CurrentUser(6L, UserRole.REVIEWER, 31L));    // another buyer company
        assertRefused(new CurrentUser(7L, UserRole.BUYER, 31L));
    }

    @Test
    void aDocumentTheEvaluationDidNotUseIsRefused() {
        when(document.id()).thenReturn(6L);

        assertRefused(new CurrentUser(3L, UserRole.REVIEWER, BUYER));
    }

    private void assertAllowed(CurrentUser user) {
        assertThatCode(() -> access.requireCanView(user, document)).doesNotThrowAnyException();
    }

    private void assertRefused(CurrentUser user) {
        assertThatThrownBy(() -> access.requireCanView(user, document)).isInstanceOf(ForbiddenException.class);
    }
}
