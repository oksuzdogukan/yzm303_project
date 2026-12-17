package com.localready.organization;

import java.util.Locale;

/** One rule for e-mail addresses, used everywhere a user is created or looked up. */
public final class Emails {

    private Emails() {
    }

    /**
     * Trims and lower-cases. Locale.ROOT on purpose: with the Turkish locale,
     * "ADMIN@X.COM".toLowerCase() gives "admın@x.com" (dotless ı), and the user could never log in.
     */
    public static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
