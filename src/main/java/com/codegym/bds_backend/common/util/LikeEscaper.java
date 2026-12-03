package com.codegym.bds_backend.common.util;

import java.util.Locale;

/**
 * Builds LIKE patterns that treat user input literally. Uses '!' as the escape character because a backslash is
 * itself an escape character inside MySQL string literals.
 */
public final class LikeEscaper {

    public static final char ESCAPE_CHAR = '!';

    private LikeEscaper() {
    }

    public static String escape(String value) {
        return value
                .replace(String.valueOf(ESCAPE_CHAR), "" + ESCAPE_CHAR + ESCAPE_CHAR)
                .replace("%", ESCAPE_CHAR + "%")
                .replace("_", ESCAPE_CHAR + "_");
    }

    /** Lower-cased "contains" pattern, to be compared with {@code lower(column)}. */
    public static String containsPattern(String keyword) {
        return "%" + escape(keyword.trim().toLowerCase(Locale.ROOT)) + "%";
    }
}
