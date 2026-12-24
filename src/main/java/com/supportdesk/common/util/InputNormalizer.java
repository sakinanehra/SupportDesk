package com.supportdesk.common.util;

import java.util.Locale;

/** Normalises user input before it is compared or stored. */
public final class InputNormalizer {

    private InputNormalizer() {
    }

    public static String text(String value) {
        return value == null ? null : value.trim();
    }

    /** Trims; returns null when the result is empty. Useful for optional text fields. */
    public static String textOrNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static String email(String value) {
        return value == null ? null : value.trim().toLowerCase(Locale.ROOT);
    }

    public static String slug(String value) {
        return value == null ? null : value.trim().toLowerCase(Locale.ROOT);
    }

    /** The escape character used in LIKE queries (see likePattern). '!' is safe on every database. */
    public static final char LIKE_ESCAPE = '!';

    /**
     * Builds a safe "contains" pattern for LIKE queries: lower-cased, with the wildcard characters
     * % and _ (and the escape character itself) escaped, so user input can never act as a wildcard.
     * Use it together with LIKE_ESCAPE. Returns null for blank input.
     */
    public static String likePattern(String value) {
        String trimmed = textOrNull(value);
        if (trimmed == null) {
            return null;
        }
        String escaped = trimmed.toLowerCase(Locale.ROOT)
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
        return "%" + escaped + "%";
    }
}
