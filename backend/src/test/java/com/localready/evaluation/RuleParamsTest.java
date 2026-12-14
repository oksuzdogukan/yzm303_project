package com.localready.evaluation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class RuleParamsTest {

    @Test
    void readsValuesOfTheExpectedType() {
        RuleParams params = RuleParams.of(Map.of(
                "minRemainingDays", 30,
                "years", 5L,
                "guidance", "  At least 2 similar projects in the last 3 years ",
                "documentTypes", List.of("ISO_45001", "OHSAS_18001")));

        assertThat(params.requireInt("minRemainingDays")).isEqualTo(30);
        assertThat(params.requireNonNegativeInt("years")).isEqualTo(5);
        assertThat(params.requireString("guidance")).isEqualTo("At least 2 similar projects in the last 3 years");
        assertThat(params.requireStringList("documentTypes")).containsExactly("ISO_45001", "OHSAS_18001");
    }

    @Test
    void missingKeyNamesTheKey() {
        assertThatThrownBy(() -> RuleParams.empty().requireInt("minRemainingDays"))
                .isInstanceOf(InvalidRuleParamsException.class)
                .hasMessageContaining("minRemainingDays")
                .hasMessageContaining("is missing");
    }

    @Test
    void nullValueCountsAsMissing() {
        Map<String, Object> values = new HashMap<>();
        values.put("years", null);

        assertThatThrownBy(() -> RuleParams.of(values).requireInt("years"))
                .isInstanceOf(InvalidRuleParamsException.class)
                .hasMessageContaining("is missing");
    }

    @Test
    void rejectsWrongTypes() {
        RuleParams params = RuleParams.of(Map.of(
                "asText", "30",
                "asDecimal", 30.5,
                "tooBig", 10_000_000_000L,
                "notAList", "ISO_9001"));

        assertThatThrownBy(() -> params.requireInt("asText")).isInstanceOf(InvalidRuleParamsException.class);
        assertThatThrownBy(() -> params.requireInt("asDecimal")).isInstanceOf(InvalidRuleParamsException.class);
        assertThatThrownBy(() -> params.requireInt("tooBig")).isInstanceOf(InvalidRuleParamsException.class);
        assertThatThrownBy(() -> params.requireStringList("notAList")).isInstanceOf(InvalidRuleParamsException.class);
    }

    @Test
    void rejectsNegativeWhereNotAllowed() {
        assertThatThrownBy(() -> RuleParams.of(Map.of("years", -1)).requireNonNegativeInt("years"))
                .isInstanceOf(InvalidRuleParamsException.class)
                .hasMessageContaining("must not be negative");
    }

    @Test
    void rejectsBlankTextAndBadLists() {
        RuleParams params = RuleParams.of(Map.of(
                "blank", "   ",
                "emptyList", List.of(),
                "mixedList", List.of("ISO_9001", 42)));

        assertThatThrownBy(() -> params.requireString("blank")).isInstanceOf(InvalidRuleParamsException.class);
        assertThatThrownBy(() -> params.requireStringList("emptyList")).isInstanceOf(InvalidRuleParamsException.class);
        assertThatThrownBy(() -> params.requireStringList("mixedList")).isInstanceOf(InvalidRuleParamsException.class);
    }

    @Test
    void isACopyAndCannotBeChanged() {
        Map<String, Object> original = new HashMap<>(Map.of("years", 5));
        RuleParams params = RuleParams.of(original);

        original.put("years", 1);

        assertThat(params.requireInt("years")).isEqualTo(5);
        assertThatThrownBy(() -> params.asMap().put("years", 1))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void returnedListCannotBeChanged() {
        List<String> types = new ArrayList<>(List.of("ISO_9001"));
        List<String> read = RuleParams.of(Map.of("documentTypes", types)).requireStringList("documentTypes");

        assertThatThrownBy(() -> read.add("ISO_14001")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void nestedListsAreCopiedToo() {
        List<String> types = new ArrayList<>(List.of("ISO_45001"));
        RuleParams params = RuleParams.of(Map.of("documentTypes", types));

        types.add("OHSAS_18001");

        assertThat(params.requireStringList("documentTypes")).containsExactly("ISO_45001");
    }

    @Test
    @SuppressWarnings("unchecked")
    void nestedListCannotBeChangedThroughAsMap() {
        RuleParams params = RuleParams.of(Map.of("documentTypes", new ArrayList<>(List.of("ISO_9001"))));

        List<Object> nested = (List<Object>) params.asMap().get("documentTypes");

        assertThatThrownBy(() -> nested.add("ISO_14001")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void mapsInsideListsAreCopiedToo() {
        Map<String, Object> inner = new HashMap<>(Map.of("code", "ISO_9001"));
        RuleParams params = RuleParams.of(Map.of("items", new ArrayList<>(List.of(inner))));

        inner.put("code", "CHANGED");

        Map<String, Object> copied = (Map<String, Object>) ((List<Object>) params.asMap().get("items")).get(0);
        assertThat(copied).containsEntry("code", "ISO_9001");
        assertThatThrownBy(() -> copied.put("code", "X")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void nullInsideAListIsKeptAndRejectedOnRead() {
        List<String> types = new ArrayList<>();
        types.add("ISO_9001");
        types.add(null);
        RuleParams params = RuleParams.of(Map.of("documentTypes", types));

        assertThatThrownBy(() -> params.requireStringList("documentTypes"))
                .isInstanceOf(InvalidRuleParamsException.class);
    }

    @Test
    void equalWhenSameValues() {
        assertThat(RuleParams.of(Map.of("years", 5))).isEqualTo(RuleParams.of(Map.of("years", 5)));
    }
}
