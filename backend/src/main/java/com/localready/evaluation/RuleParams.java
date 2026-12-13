package com.localready.evaluation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Read-only parameters of one criterion, e.g. {@code {"documentTypes": ["ISO_9001"], "minRemainingDays": 30}}.
 *
 * <p>The criteria module reads the JSONB column into a plain {@code Map} and wraps it here,
 * so the rule engine does not depend on any JSON library. Each Creator reads only the keys
 * of its own rule type with the {@code require...} methods, which throw
 * {@link InvalidRuleParamsException} with a readable message instead of a ClassCastException.
 */
public final class RuleParams {

    private final Map<String, Object> values;

    private RuleParams(Map<String, Object> values) {
        this.values = values;
    }

    /** Copies the given map; later changes to the original do not affect this object. */
    public static RuleParams of(Map<String, ?> values) {
        Objects.requireNonNull(values, "values");
        return new RuleParams(Collections.unmodifiableMap(new LinkedHashMap<>(values)));
    }

    public static RuleParams empty() {
        return of(Map.of());
    }

    /** Raw values, e.g. to write them back to the database. Unmodifiable. */
    public Map<String, Object> asMap() {
        return values;
    }

    public int requireInt(String key) {
        Object value = require(key);
        // JSON parsers return Integer or Long for whole numbers; 30.5 or "30" is a mistake.
        if (value instanceof Integer || value instanceof Long || value instanceof Short || value instanceof Byte) {
            long number = ((Number) value).longValue();
            if (number >= Integer.MIN_VALUE && number <= Integer.MAX_VALUE) {
                return (int) number;
            }
        }
        throw invalid(key, "must be a whole number", value);
    }

    public int requireNonNegativeInt(String key) {
        int number = requireInt(key);
        if (number < 0) {
            throw invalid(key, "must not be negative", number);
        }
        return number;
    }

    public String requireString(String key) {
        Object value = require(key);
        if (value instanceof String text && !text.isBlank()) {
            return text.strip();
        }
        throw invalid(key, "must be non-blank text", value);
    }

    /** A non-empty list whose elements are all non-blank strings. */
    public List<String> requireStringList(String key) {
        Object value = require(key);
        if (!(value instanceof List<?> list) || list.isEmpty()) {
            throw invalid(key, "must be a non-empty list", value);
        }
        List<String> result = new ArrayList<>(list.size());
        for (Object element : list) {
            if (!(element instanceof String text) || text.isBlank()) {
                throw invalid(key, "must contain only text", value);
            }
            result.add(text.strip());
        }
        return List.copyOf(result);
    }

    private Object require(String key) {
        Object value = values.get(key);
        if (value == null) {
            throw new InvalidRuleParamsException("Parameter '" + key + "' is missing");
        }
        return value;
    }

    private static InvalidRuleParamsException invalid(String key, String problem, Object value) {
        return new InvalidRuleParamsException("Parameter '" + key + "' " + problem + " (got: " + value + ")");
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RuleParams that && values.equals(that.values);
    }

    @Override
    public int hashCode() {
        return values.hashCode();
    }

    @Override
    public String toString() {
        return "RuleParams" + values;
    }
}
