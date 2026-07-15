/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package dev.uilab.garnish.fuzzy;

import java.util.Arrays;

/**
 * The outcome of matching a query against a single candidate string.
 * <p>
 * A higher {@link #score()} means a better match. {@link #positions()} holds the
 * indices (into the candidate) of the characters that matched the query, in
 * ascending order; these drive highlighting in a picker UI.
 *
 * @param score     the match score; higher is better
 * @param positions ascending candidate indices of matched characters; never null, may be empty
 */
public record MatchResult(int score, int[] positions) {

    /** Shared empty position array to avoid allocation for empty-query matches. */
    private static final int[] NO_POSITIONS = new int[0];

    public MatchResult {
        if (positions == null || positions.length == 0) {
            positions = NO_POSITIONS;
        } else {
            positions = positions.clone();
        }
    }

    /**
     * Returns the matched candidate indices in ascending order; never null.
     * The returned array is a defensive copy, so callers may mutate it freely.
     *
     * @return a copy of the matched positions (empty if none)
     */
    @Override
    public int[] positions() {
        return positions.length == 0 ? NO_POSITIONS : positions.clone();
    }

    /**
     * Creates a result with a score and no recorded positions.
     *
     * @param score the match score
     * @return a result carrying the score and an empty position array
     */
    public static MatchResult of(int score) {
        return new MatchResult(score, NO_POSITIONS);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        return o instanceof MatchResult other
                && score == other.score
                && Arrays.equals(positions, other.positions);
    }

    @Override
    public int hashCode() {
        return 31 * score + Arrays.hashCode(positions);
    }

    @Override
    public String toString() {
        return "MatchResult[score=" + score + ", positions=" + Arrays.toString(positions) + "]";
    }
}
