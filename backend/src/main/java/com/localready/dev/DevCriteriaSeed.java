package com.localready.dev;

import java.util.List;
import java.util.Map;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.localready.criteria.CriteriaQueryService;
import com.localready.criteria.CriteriaService;
import com.localready.criteria.RequirementInput;
import com.localready.evaluation.RuleParams;
import com.localready.evaluation.RuleType;
import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.UserRole;

/**
 * DEV ONLY. Creates and publishes the demo criteria set of the buyer (guide section 3.2)
 * when the application starts, so the screens can be tried before the criteria screen exists.
 *
 * <p>It goes through {@link CriteriaService} like a real buyer would, so the rules are
 * validated by the real rule engine and ids come from the database. It does nothing if the
 * demo buyer already has a criteria set, so restarting the app does not add copies.
 */
@Component
@Profile("dev")
class DevCriteriaSeed implements ApplicationRunner {

    static final String SET_NAME = "Welding subcontractor qualification";

    private static final CurrentUser BUYER =
            new CurrentUser(4L, UserRole.BUYER, DevData.BUYER);

    private final CriteriaService criteria;
    private final CriteriaQueryService queries;

    DevCriteriaSeed(CriteriaService criteria, CriteriaQueryService queries) {
        this.criteria = criteria;
        this.queries = queries;
    }

    @Override
    @Transactional   // all or nothing: never leave a half-built set behind
    public void run(ApplicationArguments args) {
        if (!queries.list(BUYER).isEmpty()) {
            return;
        }
        long setId = criteria.createSet(BUYER, SET_NAME,
                "Demo criteria of Anadolu Makina for welding subcontractors");
        long versionId = queries.versions(BUYER, setId).getFirst().id();   // a new set starts with draft v1

        add(setId, versionId, "Valid ISO 9001", RuleType.DOCUMENT_VALID,
                Map.of("documentTypes", List.of("ISO_9001"), "minRemainingDays", 30), true, 3);
        add(setId, versionId, "OHS certificate", RuleType.DOCUMENT_VALID,
                Map.of("documentTypes", List.of("ISO_45001", "OHSAS_18001"), "minRemainingDays", 0), true, 3);
        add(setId, versionId, "At least 5 years of experience", RuleType.MIN_EXPERIENCE_YEARS,
                Map.of("years", 5), true, 2);
        add(setId, versionId, "Reference projects", RuleType.MANUAL_CHECK,
                Map.of("guidance", "Check the reference project documents"), true, 2);
        add(setId, versionId, "ISO 14001", RuleType.DOCUMENT_VALID,
                Map.of("documentTypes", List.of("ISO_14001"), "minRemainingDays", 0), false, 1);

        criteria.publish(BUYER, setId, versionId);
    }

    private void add(long setId, long versionId, String name, RuleType type,
                     Map<String, ?> params, boolean mandatory, int weight) {
        criteria.addRequirement(BUYER, setId, versionId,
                new RequirementInput(name, "", type, RuleParams.of(params), mandatory, weight));
    }
}
