/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.fuzzy;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("FzfV2Matcher")
class FzfV2MatcherTest {

  private final FuzzyMatcher matcher = new FzfV2Matcher();

  private int score(String query, String candidate) {
    return matcher.match(query, candidate).orElseThrow().score();
  }

  private List<String> ranked(String query, String... candidates) {
    return matcher.rank(query, List.of(candidates), Function.identity()).stream()
        .map(FuzzyMatcher.Scored::item)
        .toList();
  }

  // ── matching ──────────────────────────────────────────────────────────

  @Nested
  @DisplayName("matching — candidates containing the pattern score > 0")
  class Matching {

    @Test
    @DisplayName("matches when query is a subsequence of the candidate")
    void matches_whenQueryIsSubsequence() {
      assertThat(matcher.match("gco", "git checkout")).isPresent();
    }

    @Test
    @DisplayName("returns empty when query is not a subsequence")
    void noMatch_whenNotSubsequence() {
      assertThat(matcher.match("xyz", "git checkout")).isEmpty();
    }

    @Test
    @DisplayName("returns empty when query is longer than the candidate")
    void noMatch_whenQueryLongerThanCandidate() {
      assertThat(matcher.match("checkout", "co")).isEmpty();
    }

    @Test
    @DisplayName("empty query matches everything with score zero")
    void emptyQuery_matchesEverythingWithZeroScore() {
      MatchResult result = matcher.match("", "anything").orElseThrow();
      assertThat(result.score()).isZero();
      assertThat(result.positions()).isEmpty();
    }

    @Test
    @DisplayName("empty candidate does not match a non-empty query")
    void emptyCandidate_doesNotMatchNonEmptyQuery() {
      assertThat(matcher.match("a", "")).isEmpty();
    }
  }

  // ── positions ─────────────────────────────────────────────────────────

  @Nested
  @DisplayName("positions — matched character indices are correct")
  class Positions {

    @Test
    @DisplayName("positions point to the matched characters in the candidate")
    void positions_pointToMatchedChars() {
      MatchResult result = matcher.match("gco", "git checkout").orElseThrow();
      int[] p = result.positions();
      assertThat(p).hasSize(3);
      assertThat("git checkout".charAt(p[0])).isEqualTo('g');
      assertThat("git checkout".charAt(p[1])).isEqualTo('c');
      assertThat("git checkout".charAt(p[2])).isEqualTo('o');
    }

    @Test
    @DisplayName("positions are in ascending order")
    void positions_areAscending() {
      int[] p = matcher.match("abc", "a_xb_yc").orElseThrow().positions();
      assertThat(p).isSorted();
    }

    @Test
    @DisplayName("positions prefer word boundaries over mid-word matches")
    void positions_preferWordBoundaries() {
      // "ab" should align to the two boundary letters in "a-b" rather than elsewhere.
      int[] p = matcher.match("ab", "a-bb").orElseThrow().positions();
      assertThat(p[0]).isEqualTo(0);
      assertThat(p[1]).isEqualTo(2);
    }

    @Test
    @DisplayName("every position matches the corresponding query character case-insensitively")
    void everyPositionMatchesQueryCharCaseInsensitively() {
      String query = "gco";
      int[] p = matcher.match(query, "Git Checkout").orElseThrow().positions();
      for (int i = 0; i < p.length; i++) {
        char textChar = Character.toLowerCase("Git Checkout".charAt(p[i]));
        assertThat(textChar).isEqualTo(query.charAt(i));
      }
    }
  }

  // ── scoring / ranking ───────────────────────────────────────────────────

  @Nested
  @DisplayName("ranking — boundary bonuses and gap penalties determine order")
  class Ranking {

    @Test
    @DisplayName("boundary match outranks a mid-word match")
    void boundaryMatch_outranksMidWord() {
      // "app" at the start of a word beats "app" buried inside one.
      assertThat(score("app", "my-app")).isGreaterThan(score("app", "scrapple"));
    }

    @Test
    @DisplayName("consecutive run outranks scattered matches")
    void consecutiveRun_outranksScattered() {
      assertThat(score("abc", "abcxxxx")).isGreaterThan(score("abc", "axbxcxx"));
    }

    @Test
    @DisplayName("prefix match outranks suffix match")
    void prefixMatch_outranksSuffixMatch() {
      assertThat(score("co", "config")).isGreaterThan(score("co", "ranco"));
    }

    @Test
    @DisplayName("shorter candidate outranks a longer one when alignment is similar")
    void shorterCandidate_outranksLonger_whenAlignmentSimilar() {
      List<String> result = ranked("src", "src", "source-files-directory");
      assertThat(result).first().isEqualTo("src");
    }

    @Test
    @DisplayName("camelCase hump match is rewarded over mid-word alignment")
    void camelCaseHump_isRewarded() {
      // "fb" matching the F and B humps of camelCase beats a mid-word alignment.
      assertThat(score("fb", "FooBar")).isGreaterThan(score("fb", "affable"));
    }

    @Test
    @DisplayName("rank() drops non-matches and orders remaining candidates by score")
    void rank_dropsNonMatchesAndOrdersByScore() {
      List<String> result = ranked("cfg", "config", "configure", "haystack", "cfg");
      assertThat(result).containsExactly("cfg", "config", "configure");
      assertThat(result).doesNotContain("haystack");
    }

    @Test
    @DisplayName("rank() is stable when candidates have equal scores")
    void rank_isStableForTies() {
      // Identical candidates score identically; input order must be preserved.
      List<String> result = ranked("a", "a1", "a2", "a3");
      assertThat(result).containsExactly("a1", "a2", "a3");
    }
  }

  // ── case handling ─────────────────────────────────────────────────────

  @Nested
  @DisplayName("case handling — SMART/SENSITIVE/INSENSITIVE modes")
  class CaseHandling {

    @Test
    @DisplayName("SMART mode is case-insensitive when the query is all lowercase")
    void smartCase_isInsensitive_whenQueryLowercase() {
      assertThat(matcher.match("gco", "Git Checkout")).isPresent();
    }

    @Test
    @DisplayName("SMART mode is case-sensitive when the query contains uppercase")
    void smartCase_isSensitive_whenQueryHasUppercase() {
      assertThat(matcher.match("GC", "git checkout")).isEmpty();
      assertThat(matcher.match("GC", "Git Checkout")).isPresent();
    }

    @Test
    @DisplayName("INSENSITIVE mode ignores case even with an uppercase query")
    void insensitiveMode_ignoresCaseEvenWithUppercaseQuery() {
      FuzzyMatcher insensitive = new FzfV2Matcher(CaseMode.INSENSITIVE);
      assertThat(insensitive.match("GC", "git checkout")).isPresent();
    }

    @Test
    @DisplayName("SENSITIVE mode respects case even with a lowercase query")
    void sensitiveMode_respectsCaseEvenWithLowercaseQuery() {
      FuzzyMatcher sensitive = new FzfV2Matcher(CaseMode.SENSITIVE);
      assertThat(sensitive.match("gc", "Git Checkout")).isEmpty();
    }
  }

  // ── robustness ──────────────────────────────────────────────────────────

  @Nested
  @DisplayName("robustness — empty or edge-case inputs do not throw")
  class Robustness {

    @Test
    @DisplayName("handles unicode candidates without error")
    void handlesUnicodeCandidates() {
      MatchResult result = matcher.match("caf", "café résumé").orElseThrow();
      assertThat(result.positions()).hasSize(3);
    }

    @Test
    @DisplayName("handles candidates with repeated characters")
    void handlesRepeatedCharacters() {
      // "banana" is b-a-n-a-n-a, so "aaa" matches the three a's.
      assertThat(matcher.match("aaa", "banana")).isPresent();
      assertThat(matcher.match("aaaa", "banana")).isEmpty();
      assertThat(matcher.match("aaa", "aaardvark")).isPresent();
    }

    @Test
    @DisplayName("handles a very long candidate")
    void handlesLongCandidate() {
      String candidate = "x".repeat(5000) + "needle";
      Optional<MatchResult> result = matcher.match("needle", candidate);
      assertThat(result).isPresent();
      assertThat(result.get().positions()).hasSize(6);
    }

    @Test
    @DisplayName("handles a very long query")
    void handlesLongQuery() {
      String query = "a".repeat(200);
      String candidate = "a".repeat(200) + "tail";
      Optional<MatchResult> result = matcher.match(query, candidate);
      assertThat(result).isPresent();
      assertThat(result.get().positions()).hasSize(200);
    }

    @Test
    @DisplayName("handles surrogate pairs using code-point positions")
    void handlesSurrogatePairs_withCodePointPositions() {
      // "a🍎b" — the apple emoji is one code point but two UTF-16 chars.
      MatchResult result = matcher.match("ab", "a🍎b").orElseThrow();
      assertThat(result.positions()).containsExactly(0, 2); // code-point indices
      MatchResult emoji = matcher.match("🍎", "a🍎b").orElseThrow();
      assertThat(emoji.positions()).containsExactly(1);
    }

    @Test
    @DisplayName("exact full match covers the whole string consecutively")
    void exactFullMatch_coversWholeStringConsecutively() {
      MatchResult result = matcher.match("abc", "abc").orElseThrow();
      assertThat(result.positions()).containsExactly(0, 1, 2);
    }

    @Test
    @DisplayName("whitespace in query matches spaces in the candidate")
    void whitespaceQuery_matchesSpaceInCandidate() {
      assertThat(matcher.match("a b", "a b c")).isPresent();
    }
  }

  // ── tiebreak / length ──────────────────────────────────────────────────

  @Nested
  @DisplayName("tiebreak — shorter candidates win when scores are equal")
  class Tiebreak {

    @Test
    @DisplayName("rank tiebreak uses code-point count, not UTF-16 length")
    void rank_tiebreakByLength_usesCodePointCount() {
      // "a😀" has cp=2, UTF-16 len=3; "abc" has cp=3, UTF-16 len=3.
      // Equal score (both match "a" at start), equal UTF-16 length — only code-point count differs.
      // Correct tiebreak: "a😀" (cp=2) ranks before "abc" (cp=3); UTF-16 would leave order stable.
      FuzzyMatcher insensitive = new FzfV2Matcher(CaseMode.INSENSITIVE);
      List<String> result =
          insensitive.rank("a", List.of("abc", "a😀"), Function.identity()).stream()
              .map(FuzzyMatcher.Scored::item)
              .toList();
      assertThat(result)
          .as(
              "'a😀' (2 code points) should rank before 'abc' (3 code points) when scores are equal")
          .containsExactly("a😀", "abc");
    }

    @Test
    @DisplayName("single character query prefers a word-boundary position")
    void singleCharQuery_prefersWordBoundaryPosition() {
      // "a" in "x_abc" — the 'a' at position 2 (after '_') is a word boundary,
      // so the algorithm should prefer matching there rather than inside a word.
      MatchResult result = matcher.match("a", "x_abc").orElseThrow();
      assertThat(result.positions()[0])
          .as(
              "'a' should match at position 2 (word boundary after '_'), not at an earlier mid-word position")
          .isEqualTo(2);
    }
  }

  // ── determinism ──────────────────────────────────────────────────────────

  @Nested
  @DisplayName("determinism — identical input always produces identical output")
  class Determinism {

    @Test
    @DisplayName("match is deterministic across repeated calls")
    void match_isDeterministic_acrossRepeatedCalls() {
      MatchResult first = matcher.match("gco", "git checkout").orElseThrow();
      MatchResult second = matcher.match("gco", "git checkout").orElseThrow();
      assertThat(second).isEqualTo(first);
    }

    @Test
    @DisplayName("rank with empty query preserves input order")
    void rank_emptyQuery_preservesInputOrder() {
      // Empty query must keep input order, NOT reorder by candidate length.
      List<String> result = ranked("", "zzz", "aa", "m");
      assertThat(result).containsExactly("zzz", "aa", "m");
    }
  }
}
