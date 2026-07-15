/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.fuzzy;

/**
 * Scoring constants and character classification for the fzf v2 algorithm.
 * <p>
 * Values mirror upstream fzf ({@code src/algo/algo.go}) so ranking feels familiar.
 */
final class Scoring {

    private Scoring() {
    }

    /** Base reward for a matched character. */
    static final int SCORE_MATCH = 16;
    /** Penalty for opening a gap (a run of unmatched characters). */
    static final int SCORE_GAP_START = -3;
    /** Penalty for extending an existing gap by one character. */
    static final int SCORE_GAP_EXTENSION = -1;

    /**
     * Bonus when a match sits at a word boundary (after a non-word char). Equal to
     * {@code SCORE_MATCH / 2}; the strongest boundary the {@link #BONUS_BOUNDARY_WHITE}
     * and {@link #BONUS_BOUNDARY_DELIMITER} variants build on.
     */
    static final int BONUS_BOUNDARY = SCORE_MATCH / 2;
    /** Bonus for a match immediately following a camelCase hump. */
    static final int BONUS_CAMEL_123 = BONUS_BOUNDARY + SCORE_GAP_EXTENSION;
    /** Bonus for consecutive matched characters. */
    static final int BONUS_CONSECUTIVE = -(SCORE_GAP_START + SCORE_GAP_EXTENSION);
    /** Multiplier applied to the boundary bonus for the very first matched character. */
    static final int BONUS_FIRST_CHAR_MULTIPLIER = 2;
    /** Boundary bonus when the preceding character is whitespace (or the string start). */
    static final int BONUS_BOUNDARY_WHITE = BONUS_BOUNDARY + 2;
    /** Boundary bonus when the preceding character is a path/field delimiter. */
    static final int BONUS_BOUNDARY_DELIMITER = BONUS_BOUNDARY + 1;

    // Character classes, ordered so that "is a word char" is a single comparison.
    static final int CHAR_WHITE = 0;
    static final int CHAR_NON_WORD = 1;
    static final int CHAR_DELIMITER = 2;
    static final int CHAR_LOWER = 3;
    static final int CHAR_UPPER = 4;
    static final int CHAR_DIGIT = 5;

    // Only ASCII chars here; charClass() reaches indexOf() only when c < 128.
    private static final String WHITE_CHARS = " \t\n\f\r";
    private static final String DELIMITER_CHARS = "/,:;|";

    static int charClass(int c) {
        if (c >= 'a' && c <= 'z') {
            return CHAR_LOWER;
        }
        if (c >= 'A' && c <= 'Z') {
            return CHAR_UPPER;
        }
        if (c >= '0' && c <= '9') {
            return CHAR_DIGIT;
        }
        if (c < 128) {
            if (WHITE_CHARS.indexOf(c) >= 0) {
                return CHAR_WHITE;
            }
            return DELIMITER_CHARS.indexOf(c) >= 0 ? CHAR_DELIMITER : CHAR_NON_WORD;
        }
        if (Character.isLowerCase(c)) {
            return CHAR_LOWER;
        }
        if (Character.isUpperCase(c)) {
            return CHAR_UPPER;
        }
        if (Character.isDigit(c)) {
            return CHAR_DIGIT;
        }
        if (Character.isWhitespace(c)) {
            return CHAR_WHITE;
        }
        return CHAR_NON_WORD;
    }

    /**
     * Computes the boundary bonus for a character given the class of the character
     * before it, mirroring fzf's differentiated boundaries: a word character scores
     * highest after whitespace, next after a delimiter, then after any other non-word
     * character; camelCase humps and letter-to-digit transitions get their own bonus.
     *
     * @param prevClass character class of the preceding character (or CHAR_WHITE at start)
     * @param currClass character class of the current character
     * @return the bonus to apply at this position
     */
    static int bonusFor(int prevClass, int currClass) {
        if (currClass > CHAR_NON_WORD) {
            int boundary = switch (prevClass) {
                case CHAR_WHITE -> BONUS_BOUNDARY_WHITE;
                case CHAR_DELIMITER -> BONUS_BOUNDARY_DELIMITER;
                case CHAR_NON_WORD -> BONUS_BOUNDARY;
                default -> 0;
            };
            if (boundary > 0) return boundary;
        }
        if ((prevClass == CHAR_LOWER && currClass == CHAR_UPPER)
                || (prevClass != CHAR_DIGIT && currClass == CHAR_DIGIT)) {
            // camelCase hump or letter-to-digit transition.
            return BONUS_CAMEL_123;
        }
        return 0;
    }
}
