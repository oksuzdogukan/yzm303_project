package com.localready.dev;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.localready.assessment.DocumentSnapshot;
import com.localready.assessment.port.CriteriaVersionProvider;
import com.localready.assessment.port.SupplierFactsProvider;
import com.localready.evaluation.RequirementSpec;
import com.localready.evaluation.RuleParams;
import com.localready.evaluation.RuleType;
import com.localready.search.port.SupplierDirectory;

/**
 * DEV ONLY. The demo scenario of the guide (section 1.2 and 3.2): a buyer with one criteria
 * version and three suppliers. Document dates are relative to "today" so the demo never ages.
 */
@Component
@Profile("dev")
class DevData implements CriteriaVersionProvider, SupplierFactsProvider, SupplierDirectory {

    static final long BUYER = 30L;
    static final long VERSION = 20L;
    static final long YILDIZ = 10L;
    static final long DEMIR = 11L;
    static final long CAM = 12L;

    record DevRequirement(Long id, String name, RuleType ruleType, RuleParams params, boolean mandatory, int weight)
            implements RequirementSpec {
    }

    private static final List<RequirementSpec> REQUIREMENTS = List.of(
            new DevRequirement(1L, "Valid ISO 9001 (at least 30 days left)", RuleType.DOCUMENT_VALID,
                    RuleParams.of(Map.of("documentTypes", List.of("ISO_9001"), "minRemainingDays", 30)), true, 3),
            new DevRequirement(2L, "OHS certificate (ISO 45001 or OHSAS 18001)", RuleType.DOCUMENT_VALID,
                    RuleParams.of(Map.of("documentTypes", List.of("ISO_45001", "OHSAS_18001"), "minRemainingDays", 0)), true, 3),
            new DevRequirement(3L, "At least 5 years of industry experience", RuleType.MIN_EXPERIENCE_YEARS,
                    RuleParams.of(Map.of("years", 5)), true, 2),
            new DevRequirement(4L, "At least 2 similar reference projects in the last 3 years", RuleType.MANUAL_CHECK,
                    RuleParams.of(Map.of("guidance", "Check the reference project documents")), true, 2),
            new DevRequirement(5L, "ISO 14001 (optional)", RuleType.DOCUMENT_VALID,
                    RuleParams.of(Map.of("documentTypes", List.of("ISO_14001"), "minRemainingDays", 0)), false, 1));

    private static final List<SupplierProfile> SUPPLIERS = List.of(
            new SupplierProfile(YILDIZ, "Yıldız Kaynak Atölyesi", "Welding", "Kocaeli"),
            new SupplierProfile(DEMIR, "Demir Metal San.", "Welding", "İstanbul"),
            new SupplierProfile(CAM, "Cam Boya Ltd.", "Painting", "Kocaeli"));

    private final Clock clock;

    DevData(Clock clock) {
        this.clock = clock;
    }

    // ---- CriteriaVersionProvider ------------------------------------------------------------

    @Override
    public List<RequirementSpec> requirementsOf(long criteriaVersionId) {
        requireVersion(criteriaVersionId);
        return REQUIREMENTS;
    }

    @Override
    public boolean isAvailableForNewApplication(long criteriaVersionId) {
        requireVersion(criteriaVersionId);
        return true;                        // the only demo version is the latest, and not archived
    }

    @Override
    public long ownerOrganizationOf(long criteriaVersionId) {
        requireVersion(criteriaVersionId);
        return BUYER;
    }

    private static void requireVersion(long criteriaVersionId) {
        if (criteriaVersionId != VERSION) {
            throw new IllegalArgumentException("Dev data has only criteria version " + VERSION);
        }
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
