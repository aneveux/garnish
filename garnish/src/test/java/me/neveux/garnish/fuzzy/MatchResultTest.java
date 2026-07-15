/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.fuzzy;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("MatchResult")
class MatchResultTest {

  @Test
  @DisplayName("of() creates a result with no positions")
  void of_createsResultWithNoPositions() {
    MatchResult result = MatchResult.of(7);
    assertThat(result.score()).isEqualTo(7);
    assertThat(result.positions()).isEmpty();
  }

  @Test
  @DisplayName("null positions are normalised to an empty array")
  void nullPositions_normalizeToEmpty() {
    assertThat(new MatchResult(0, null).positions()).isEmpty();
  }

  @Test
  @DisplayName("positions() returns a defensive copy")
  void positions_returnsDefensiveCopy() {
    MatchResult result = new MatchResult(10, new int[] {1, 2, 3});
    int[] first = result.positions();
    first[0] = 99;
    assertThat(result.positions()).containsExactly(1, 2, 3);
  }

  @Test
  @DisplayName("equals is based on score and array values")
  void equals_isArrayValueBased() {
    assertThat(new MatchResult(5, new int[] {1, 2}))
        .isEqualTo(new MatchResult(5, new int[] {1, 2}))
        .isNotEqualTo(new MatchResult(5, new int[] {1, 3}));
  }

  @Test
  @DisplayName("hashCode is consistent with equals")
  void hashCode_isConsistentWithEquals() {
    assertThat(new MatchResult(5, new int[] {1, 2}).hashCode())
        .isEqualTo(new MatchResult(5, new int[] {1, 2}).hashCode());
  }

  @Test
  @DisplayName("toString includes score and position values")
  void toString_showsScoreAndPositions() {
    assertThat(new MatchResult(5, new int[] {1, 2}).toString())
        .contains("score=5")
        .contains("[1, 2]");
  }
}
