package com.localready.document;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import com.localready.TestcontainersConfiguration;
import com.localready.assessment.DocumentSnapshot;
import com.localready.assessment.port.SupplierFactsProvider;
import com.localready.assessment.port.SupplierFactsProvider.SupplierFacts;
import com.localready.document.storage.StoredFile;
import com.localready.document.validation.FileType;
import com.localready.document.validation.Upload;
import com.localready.organization.Organization;
import com.localready.organization.OrganizationRepository;
import com.localready.organization.OrganizationType;

/** The real SupplierFactsProvider against PostgreSQL (not the dev profile). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class DocumentSupplierFactsTest {

    private static final byte[] PDF = "%PDF-1.7".getBytes(StandardCharsets.US_ASCII);

    @Autowired SupplierFactsProvider supplierFacts;
    @Autowired DocumentRepository documents;
    @Autowired OrganizationRepository organizations;
    @Autowired Clock clock;

    private Document save(long supplierId, String type, LocalDate issued, LocalDate expires, String sha256) {
        Upload upload = new Upload(type, issued, expires, type + ".pdf", PDF);
        StoredFile file = new StoredFile("key-" + sha256, sha256);
        return documents.save(new Document(supplierId, upload, FileType.PDF, file, 1L, Instant.now()));
    }

    @Test
    void newestDocumentOfEachTypeAndExperienceYears() {
        Organization supplier = new Organization("Yıldız Kaynak", OrganizationType.SUPPLIER);
        supplier.updateProfile("Yıldız Kaynak", "Welding", "Kocaeli", Year.now(clock).getValue() - 8, 12);
        long id = organizations.save(supplier).getId();
        save(id, "ISO_9001", LocalDate.of(2020, 1, 1), LocalDate.of(2023, 1, 1), "old-iso");
        Document renewed = save(id, "ISO_9001", LocalDate.of(2023, 1, 1), LocalDate.of(2026, 1, 1), "new-iso");
        Document tax = save(id, "TAX_CERTIFICATE", LocalDate.of(2025, 5, 1), null, "tax");
        save(id + 1000, "ISO_14001", LocalDate.of(2025, 1, 1), LocalDate.of(2028, 1, 1), "other-supplier");

        SupplierFacts facts = supplierFacts.factsOf(id);

        assertThat(facts.documents()).containsExactly(
                new DocumentSnapshot(tax.id(), "TAX_CERTIFICATE", LocalDate.of(2025, 5, 1), null, "tax"),
                new DocumentSnapshot(renewed.id(), "ISO_9001", LocalDate.of(2023, 1, 1),
                        LocalDate.of(2026, 1, 1), "new-iso"));   // expired, still given to the rule engine
        assertThat(facts.experienceYears()).isEqualTo(8);
    }

    @Test
    void supplierWithoutDocumentsOrProfile() {
        SupplierFacts facts = supplierFacts.factsOf(987_654L);

        assertThat(facts.documents()).isEmpty();
        assertThat(facts.experienceYears()).isNull();
    }
}
