package com.localready.dev;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.localready.assessment.DocumentSnapshot;
import com.localready.assessment.port.SupplierFactsProvider;
import com.localready.search.port.SupplierDirectory;

/**
 * DEV ONLY. The demo scenario of the guide (section 1.2 and 3.2): a buyer and three suppliers; criteria versions are stored in the database. Document dates are relative to "today" so the demo never ages.
 */
@Component
@Profile("dev")
class DevData implements SupplierFactsProvider, SupplierDirectory {

    static final long BUYER = 30L;
    static final long VERSION = 20L;
    static final long YILDIZ = 10L;
    static final long DEMIR = 11L;
    static final long CAM = 12L;

    // private static final List<SupplierProfile> SUPPLIERS = List.of(
    //         new SupplierProfile(YILDIZ, "YÄ±ldÄ±z Kaynak AtÃ¶lyesi", "Welding", "Kocaeli"),
    //         new SupplierProfile(DEMIR, "Demir Metal San.", "Welding", "Ä°stanbul"),
    //         new SupplierProfile(CAM, "Cam Boya Ltd.", "Painting", "Kocaeli"));

    private static final List<SupplierProfile> SUPPLIERS = List.of(
        new SupplierProfile(YILDIZ, "Yıldız Kaynak Atölyesi", "Welding", "Kocaeli"),
        new SupplierProfile(DEMIR, "Demir Metal San.", "Welding", "İstanbul"),
        new SupplierProfile(CAM, "Cam Boya Ltd.", "Painting", "Kocaeli"));

    private final Clock clock;

    DevData(Clock clock) {
        this.clock = clock;
    }

    // ---- SupplierFactsProvider --------------------------------------------------------------

    @Override
    public SupplierFacts factsOf(long supplierId) {
        LocalDate today = LocalDate.now(clock);
        if (supplierId == YILDIZ) {         // meets everything; reference projects need the reviewer
            return new SupplierFacts(List.of(
                    doc(101, "ISO_9001", today.minusYears(2), today.plusMonths(8)),
                    doc(102, "ISO_45001", today.minusYears(1), today.plusYears(2))), 8);
        }
        if (supplierId == DEMIR) {          // OHSAS 18001 expired two months ago
            return new SupplierFacts(List.of(
                    doc(201, "ISO_9001", today.minusYears(1), today.plusYears(1)),
                    doc(202, "OHSAS_18001", today.minusYears(3), today.minusMonths(2))), 6);
        }
        if (supplierId == CAM) {            // ISO 9001 ends in 10 days (< 30), only 3 years of experience
            return new SupplierFacts(List.of(
                    doc(301, "ISO_9001", today.minusYears(3), today.plusDays(10)),
                    doc(302, "ISO_45001", today.minusYears(1), today.plusYears(1)),
                    doc(303, "ISO_14001", today.minusYears(1), today.plusYears(2))), 3);
        }
        return new SupplierFacts(List.of(), null);
    }

    private static DocumentSnapshot doc(long id, String type, LocalDate issued, LocalDate expires) {
        return new DocumentSnapshot(id, type, issued, expires, "dev-sha256-" + id);
    }

    // ---- SupplierDirectory ------------------------------------------------------------------

    @Override
    public List<SupplierProfile> allSuppliers() {
        return SUPPLIERS;
    }

    @Override
    public Optional<SupplierProfile> find(long supplierId) {
        return SUPPLIERS.stream().filter(s -> s.id() == supplierId).findFirst();
    }
}
