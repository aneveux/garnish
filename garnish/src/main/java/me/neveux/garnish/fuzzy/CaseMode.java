/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.fuzzy;

/**
 * Controls how character case is compared during matching.
 */
public enum CaseMode {

    /**
     * Case-insensitive when the query is all lowercase; case-sensitive as soon as
     * the query contains any uppercase character. This mirrors fzf's default.
     */
    SMART,

    /** Always compare case-sensitively. */
    SENSITIVE,

    /** Always compare case-insensitively. */
    INSENSITIVE;

    /**
     * Resolves whether matching should be case-sensitive for the given query.
     *
     * @param query the search query
     * @return true if matching should respect case
     */
    public boolean isCaseSensitive(String query) {
        return switch (this) {
            case SENSITIVE -> true;
            case INSENSITIVE -> false;
            case SMART -> hasUpperCase(query);
        };
    }

    private static boolean hasUpperCase(String s) {
        return s.codePoints().anyMatch(Character::isUpperCase);
    }
}
