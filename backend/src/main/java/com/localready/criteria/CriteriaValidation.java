package com.localready.criteria;

final class CriteriaValidation {
    private CriteriaValidation() {}
    static String name(String value) {
        if (value == null || value.isBlank() || value.length() > 200)
            throw new IllegalArgumentException("Name must contain 1 to 200 characters");
        return value.strip();
    }
    static String description(String value) { return value == null ? "" : value; }
    static int weight(int value) {
        if (value < 0 || value > 10) throw new IllegalArgumentException("Weight must be between 0 and 10");
        return value;
    }
}
