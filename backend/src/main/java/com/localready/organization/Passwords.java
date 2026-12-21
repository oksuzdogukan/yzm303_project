package com.localready.organization;

/**
 * One rule for password length, used wherever a password is set.
 *
 * <p>Minimum 15: login is single-factor, and NIST SP 800-63B-4 section 3.1.1.2 asks for at least
 * 15 characters for a password used alone (desk research D-12, assumption A-21).
 * Maximum 72: BCrypt uses at most 72 bytes; NIST asks to allow at least 64.
 * No composition rules ("one digit, one symbol"): NIST says not to impose them.
 */
public final class Passwords {

    public static final int MIN_LENGTH = 15;
    public static final int MAX_LENGTH = 72;

    private Passwords() {
    }

    /** True if the length is within the rule. Used where Bean Validation does not run (AdminBootstrap). */
    public static boolean hasValidLength(String password) {
        return password != null && password.length() >= MIN_LENGTH && password.length() <= MAX_LENGTH;
    }
}
