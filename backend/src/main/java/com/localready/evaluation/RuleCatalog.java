package com.localready.evaluation;

import java.util.Map;
import java.util.Set;

import com.localready.evaluation.creator.DocumentValidCreator;
import com.localready.evaluation.creator.ManualCheckCreator;
import com.localready.evaluation.creator.MinExperienceCreator;
import com.localready.evaluation.creator.RuleEvaluatorCreator;

public final class RuleCatalog {
    private static final RuleCatalog INSTANCE = new RuleCatalog();
    private final Map<RuleType, RuleEvaluatorCreator> creators;

    private RuleCatalog() {
        creators = Map.of(
            RuleType.DOCUMENT_VALID, new DocumentValidCreator(),
            RuleType.MIN_EXPERIENCE_YEARS, new MinExperienceCreator(),
            RuleType.MANUAL_CHECK, new ManualCheckCreator());
    }

    public static RuleCatalog getInstance() { return INSTANCE; }

    public RuleEvaluatorCreator creatorFor(RuleType type) {
        if (type == null || !creators.containsKey(type))
            throw new UnknownRuleTypeException(type);
        return creators.get(type);
    }

    public Set<RuleType> supportedTypes() { return creators.keySet(); }
}
