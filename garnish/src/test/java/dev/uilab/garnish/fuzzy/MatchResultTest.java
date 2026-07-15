/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package dev.uilab.garnish.fuzzy;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MatchResultTest {

    @Test
    void of_createsResultWithNoPositions() {
        MatchResult result = MatchResult.of(7);
        assertThat(result.score()).isEqualTo(7);
        assertThat(result.positions()).isEmpty();
    }

    @Test
    void nullPositions_normalizeToEmpty() {
        assertThat(new MatchResult(0, null).positions()).isEmpty();
    }

    @Test
    void positions_returnsDefensiveCopy() {
        MatchResult result = new MatchResult(10, new int[] {1, 2, 3});
        int[] first = result.positions();
        first[0] = 99;
        assertThat(result.positions()).containsExactly(1, 2, 3);
    }

    @Test
    void equals_isArrayValueBased() {
        assertThat(new MatchResult(5, new int[] {1, 2}))
                .isEqualTo(new MatchResult(5, new int[] {1, 2}))
                .isNotEqualTo(new MatchResult(5, new int[] {1, 3}));
    }

    @Test
    void hashCode_isConsistentWithEquals() {
        assertThat(new MatchResult(5, new int[] {1, 2}).hashCode())
                .isEqualTo(new MatchResult(5, new int[] {1, 2}).hashCode());
    }

    @Test
    void toString_showsScoreAndPositions() {
        assertThat(new MatchResult(5, new int[] {1, 2}).toString())
                .contains("score=5")
                .contains("[1, 2]");
    }
}
