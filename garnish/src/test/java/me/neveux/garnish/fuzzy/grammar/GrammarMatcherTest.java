/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.fuzzy.grammar;

import static org.assertj.core.api.Assertions.assertThat;

import me.neveux.garnish.fuzzy.CaseMode;
import me.neveux.garnish.fuzzy.FuzzyMatcher;
import me.neveux.garnish.fuzzy.FzfV2Matcher;
import me.neveux.garnish.fuzzy.MatchResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("GrammarMatcher")
class GrammarMatcherTest {

  private final GrammarMatcher matcher = new GrammarMatcher(new FzfV2Matcher(), CaseMode.SMART);

  private boolean matches(String query, String candidate) {
    return matcher.match(query, candidate).isPresent();
  }

  // ── AND / OR ──────────────────────────────────────────────────────────

  @Nested
  @DisplayName("AND/OR — space-separated terms are AND, pipe-separated are OR")
  class AndOr {

    @Test
    @DisplayName("all AND terms must match for the query to succeed")
    void andTerms_allMustMatch() {
      assertThat(matches("git checkout", "git checkout")).isTrue();
      assertThat(matches("git zzz", "git checkout")).isFalse();
    }

    @Test
    @DisplayName("any OR term matching is sufficient for the query to succeed")
    void orTerms_anyMayMatch() {
      assertThat(matches("config | checkout", "git checkout")).isTrue();
      assertThat(matches("config | rebase", "git checkout")).isFalse();
    }
  }

  // ── operators ───────────────────────────────────────────────────────────

  @Nested
  @DisplayName("operators — prefix, suffix, exact, and negate terms")
  class Operators {

    @Test
    @DisplayName("exact term ('text) requires the literal substring to be present")
    void exactTerm_requiresSubstring() {
      assertThat(matches("'check", "git checkout")).isTrue();
      assertThat(matches("'chk", "git checkout")).isFalse();
    }

    @Test
    @DisplayName("prefix term (^text) must match at the start of the candidate")
    void prefixTerm_anchorsToStart() {
      assertThat(matches("^git", "git checkout")).isTrue();
      assertThat(matches("^checkout", "git checkout")).isFalse();
    }

    @Test
    @DisplayName("suffix term (text$) must match at the end of the candidate")
    void suffixTerm_anchorsToEnd() {
      assertThat(matches("out$", "git checkout")).isTrue();
      assertThat(matches("git$", "git checkout")).isFalse();
    }

    @Test
    @DisplayName("negate term (!text) inverts the match — candidate must NOT contain the pattern")
    void negateTerm_invertsMatch() {
      assertThat(matches("!test", "git checkout")).isTrue();
      assertThat(matches("!check", "git checkout")).isFalse();
    }

    @Test
    @DisplayName("multiple operators in one query are AND-ed together")
    void combinedOperators_areAnded() {
      assertThat(matches("^git !amend out$", "git checkout")).isTrue();
      assertThat(matches("^git !amend out$", "git commit --amend")).isFalse();
    }
  }

  // ── empty / scoring / positions ──────────────────────────────────────────

  @Nested
  @DisplayName("edge cases — empty queries, scores, and position arrays")
  class EdgeCases {

    @Test
    @DisplayName("empty query matches any candidate with score zero and no positions")
    void emptyQuery_matchesEverythingWithZeroScore() {
      MatchResult result = matcher.match("", "anything").orElseThrow();
      assertThat(result.score()).isZero();
      assertThat(result.positions()).isEmpty();
    }

    @Test
    @DisplayName("positions from multiple terms are unioned, sorted, and deduplicated")
    void positions_areUnionedAcrossTerms_sortedAndDeduped() {
      int[] positions = matcher.match("^git out$", "git checkout").orElseThrow().positions();
      assertThat(positions).containsExactly(0, 1, 2, 9, 10, 11);
    }

    @Test
    @DisplayName("score is the sum of per-term scores across all AND groups")
    void score_sumsAcrossAndGroups() {
      int single = matcher.match("^git", "git checkout").orElseThrow().score();
      int both = matcher.match("^git out$", "git checkout").orElseThrow().score();
      assertThat(both).isGreaterThan(single);
    }
  }

  // ── case handling ─────────────────────────────────────────────────────

  @Nested
  @DisplayName("case handling — SMART/SENSITIVE/INSENSITIVE modes")
  class CaseHandling {

    @Test
    @DisplayName(
        "exact term uses SMART-case: mixed-case pattern is case-sensitive, lowercase is not")
    void exactTerm_isSmartCase() {
      assertThat(matches("'Check", "git checkout")).isFalse();
      assertThat(matches("'check", "git Checkout")).isTrue();
    }

    @Test
    @DisplayName("fuzzy terms are delegated to the wrapped FuzzyMatcher with its CaseMode")
    void delegatesFuzzyTermsToWrappedMatcher() {
      FuzzyMatcher delegate = new FzfV2Matcher(CaseMode.INSENSITIVE);
      GrammarMatcher insensitive = new GrammarMatcher(delegate, CaseMode.INSENSITIVE);
      assertThat(insensitive.match("GCO", "git checkout")).isPresent();
    }

    @Test
    @DisplayName("exact term positions use code-point indices, not UTF-16 char offsets")
    void unicodeExact_positionsAreCodePointIndices() {
      // "café" has 4 code points (c=0, a=1, f=2, é=3); matching 'fé anchors at positions 2,3
      int[] positions = matcher.match("'fé", "café").orElseThrow().positions();
      assertThat(positions).containsExactly(2, 3);
    }

    @Test
    @DisplayName("exact term is case-sensitive when CaseMode.SENSITIVE")
    void exactTerm_isCaseSensitive_whenSensitiveMode() {
      GrammarMatcher sensitive = new GrammarMatcher(new FzfV2Matcher(), CaseMode.SENSITIVE);
      assertThat(sensitive.match("'Check", "checkout"))
          .as("SENSITIVE mode: 'Check must not match 'checkout'")
          .isEmpty();
    }

    @Test
    @DisplayName("exact term is case-insensitive when CaseMode.INSENSITIVE")
    void exactTerm_isInsensitive_whenInsensitiveMode() {
      GrammarMatcher insensitive = new GrammarMatcher(new FzfV2Matcher(), CaseMode.INSENSITIVE);
      assertThat(insensitive.match("'CHECK", "checkout"))
          .as("INSENSITIVE mode: 'CHECK must match 'checkout'")
          .isPresent();
    }

    @Test
    @DisplayName(
        "SMART mode: all-uppercase exact pattern 'CHECK must NOT match lowercase 'checkout'")
    void exactTerm_isCaseSensitive_whenSmartAndAllUppercase() {
      // SMART.isCaseSensitive("CHECK") = true (has uppercase) → stays uppercase → no match.
      assertThat(matcher.match("'CHECK", "checkout"))
          .as(
              "SMART mode: all-uppercase 'CHECK must NOT match 'checkout' (has uppercase → case-sensitive)")
          .isEmpty();
    }

    @Test
    @DisplayName("SMART mode: all-uppercase prefix ^GIT must NOT match lowercase 'git checkout'")
    void prefixTerm_isCaseSensitive_whenSmartAndAllUppercase() {
      // SMART.isCaseSensitive("GIT") = true (has uppercase) → stays uppercase → no match.
      assertThat(matcher.match("^GIT", "git checkout"))
          .as(
              "SMART mode: all-uppercase ^GIT must NOT match 'git checkout' (has uppercase → case-sensitive)")
          .isEmpty();
    }
  }

  // ── dedup positions ───────────────────────────────────────────────────────

  @Nested
  @DisplayName("positions — deduplication of overlapping match sets")
  class Positions {

    @Test
    @DisplayName("positions are deduped when AND groups overlap — \"'it ^git\" on \"git\"")
    void positions_deduped_whenAndGroupsOverlap() {
      // 'it matches positions [1,2] (substring "it") and ^git matches positions [0,1,2]
      // The union deduped must be exactly [0,1,2], not [0,1,1,2,2]
      int[] positions = matcher.match("'it ^git", "git").orElseThrow().positions();
      assertThat(positions)
          .as("positions from overlapping AND groups must be deduped")
          .containsExactly(0, 1, 2);
    }
  }

  // ── negated prefix ────────────────────────────────────────────────────────

  @Nested
  @DisplayName("negated prefix — !^ term excludes prefix-matched candidates")
  class NegatedPrefix {

    @Test
    @DisplayName("!^git excludes candidates starting with 'git' but not others")
    void negatePrefix_excludesCandidatesStartingWithPrefix() {
      assertThat(matcher.match("!^git", "not git"))
          .as("!^git must match 'not git' (does not start with git)")
          .isPresent();
      assertThat(matcher.match("!^git", "git checkout"))
          .as("!^git must not match 'git checkout' (starts with git)")
          .isEmpty();
    }
  }
}
