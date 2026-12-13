package com.localready.search.filter;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Makes Turkish text comparable: "İSTANBUL", "istanbul" and "Istanbul" are equal, and so are
 * "Kaynak İşleri" and "kaynak isleri" (a user may type without Turkish letters).
 */
final class Text {

    private Text() {
    }

    static String normalize(String value) {
        if (value == null) {
            return "";
        }
        String withoutMarks = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");                   // İ -> I, ş -> s, ö -> o ...
        return withoutMarks.toLowerCase(Locale.ROOT)
                .replace('ı', 'i')                           // dotless ı has no mark to strip
                .trim();
    }
}
