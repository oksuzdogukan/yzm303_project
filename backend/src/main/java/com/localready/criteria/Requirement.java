package com.localready.criteria;

import com.localready.evaluation.*;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.*;

@Entity
@Table(name = "criteria_requirements")
public class Requirement implements RequirementSpec {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "criteria_version_id", nullable = false) private CriteriaSetVersion version;
    @Column(nullable = false, length = 200) private String name;
    @Column(nullable = false, columnDefinition = "text") private String description;
    @Enumerated(EnumType.STRING) @Column(name = "rule_type", nullable = false, length = 64) private RuleType ruleType;
    @JdbcTypeCode(SqlTypes.JSON) @Column(name = "params", nullable = false, columnDefinition = "jsonb")
    private Map<String,Object> parameterValues;
    @Column(nullable = false) private boolean mandatory;
    @Column(nullable = false) private int weight;
    @Column(name = "display_order", nullable = false) private int displayOrder;
    protected Requirement() {}
    Requirement(CriteriaSetVersion version, RequirementInput input, int order) {
        this.version = version; this.displayOrder = order; replace(input);
    }
    void replace(RequirementInput input) {
        version.ensureEditable();
        this.name = input.name(); this.description = input.description();
        this.ruleType = input.ruleType(); this.parameterValues = copyMap(input.params().asMap());
        this.mandatory = input.mandatory(); this.weight = input.weight();
    }
    private static Map<String,Object> copyMap(Map<String,?> source) {
        Map<String,Object> copy = new LinkedHashMap<>();
        source.forEach((k,v) -> copy.put(k, copyValue(v))); return copy;
    }
    private static Object copyValue(Object value) {
        if (value instanceof Map<?,?> map) {
            Map<String,Object> result = new LinkedHashMap<>();
            map.forEach((k,v) -> { if (!(k instanceof String key)) throw new IllegalArgumentException("JSON keys must be strings"); result.put(key, copyValue(v)); });
            return result;
        }
        if (value instanceof List<?> list) { List<Object> result = new ArrayList<>(); list.forEach(v -> result.add(copyValue(v))); return result; }
        if (value == null || value instanceof String || value instanceof Boolean || value instanceof Number) return value;
        throw new IllegalArgumentException("Unsupported JSON parameter value");
    }
    @Override public Long id() { return id; }
    @Override public String name() { return name; }
    public String description() { return description; }
    @Override public RuleType ruleType() { return ruleType; }
    @Override public RuleParams params() { return RuleParams.of(copyMap(parameterValues)); }
    @Override public boolean mandatory() { return mandatory; }
    @Override public int weight() { return weight; }
    public int displayOrder() { return displayOrder; }
}
