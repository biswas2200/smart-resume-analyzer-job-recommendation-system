package com.resumeanalyser.account;

import java.util.Locale;

/**
 * The one spelling of an email address the app stores and looks up. Without it
 * "OWNER@example.com" and "owner@example.com" would be two accounts, and the
 * second could pass as the first wherever case is ignored (the admin list).
 */
public final class EmailNormalizer {

    private EmailNormalizer() {}

    public static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
