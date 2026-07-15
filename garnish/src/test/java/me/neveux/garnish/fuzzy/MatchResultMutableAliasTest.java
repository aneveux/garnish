/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.fuzzy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies that the MatchResult compact constructor clones the positions array,
 * so that a caller mutating the source array after construction cannot corrupt
 * the record's internal state.
 *
 * The current compact constructor does NOT clone:
 *
 *   public MatchResult {
 *       positions = positions == null ? NO_POSITIONS : positions;  // alias, not clone
 *   }
 *
 * This means the caller retains a mutable reference into the record's field,
 * breaking the immutability guarantee stated in the Javadoc.
 */
@DisplayName("Wave 1 — Bug Fixes")
class MatchResultMutableAliasTest {

    @Nested
    @DisplayName("compact constructor clones the positions array")
    class CompactConstructorClone {

        @Test
        @DisplayName("mutating the source array after construction does not affect the record")
        void constructorClonesPositions_mutationAfterCreationIsIsolated() {
            int[] source = {1, 2, 3};
            MatchResult result = new MatchResult(10, source);

            // Mutate the original array that was passed to the constructor.
            source[0] = 99;

            // The record must still hold the original values, not the mutated ones.
            assertThat(result.positions())
                    .as("positions() must reflect the values at construction time, not post-mutation")
                    .containsExactly(1, 2, 3);
        }

        @Test
        @DisplayName("mutating the source array does not corrupt score-unrelated fields")
        void constructorClonesPositions_scoreRemainsUnaffected() {
            int[] source = {5, 10};
            MatchResult result = new MatchResult(42, source);

            source[0] = 0;

            // positions() defensive copy check is separate — this verifies the
            // internal clone doesn't accidentally alias score either.
            assertThat(result.score()).isEqualTo(42);
            assertThat(result.positions())
                    .as("internal positions must be independent of source array mutation")
                    .containsExactly(5, 10);
        }

        @Test
        @DisplayName("null positions normalize to empty without NPE")
        void nullPositions_normalizeToEmpty_noException() {
            MatchResult result = new MatchResult(7, null);
            assertThat(result.positions())
                    .as("null positions must normalize to an empty array")
                    .isEmpty();
        }

        @Test
        @DisplayName("empty positions array is handled without cloning overhead")
        void emptyPositions_stayEmpty() {
            int[] empty = new int[0];
            MatchResult result = new MatchResult(3, empty);
            assertThat(result.positions()).isEmpty();
        }
    }
}
