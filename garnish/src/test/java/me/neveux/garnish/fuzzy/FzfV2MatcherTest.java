/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.fuzzy;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FzfV2MatcherTest {

    private final FuzzyMatcher matcher = new FzfV2Matcher();

    private int score(String query, String candidate) {
        return matcher.match(query, candidate).orElseThrow().score();
    }

    private List<String> ranked(String query, String... candidates) {
        return matcher.rank(query, List.of(candidates), Function.identity())
                .stream().map(FuzzyMatcher.Scored::item).toList();
    }

    // ── matching ──────────────────────────────────────────────────────────

    @Test
    void matches_whenQueryIsSubsequence() {
        assertThat(matcher.match("gco", "git checkout")).isPresent();
    }

    @Test
    void noMatch_whenNotSubsequence() {
        assertThat(matcher.match("xyz", "git checkout")).isEmpty();
    }

    @Test
    void noMatch_whenQueryLongerThanCandidate() {
        assertThat(matcher.match("checkout", "co")).isEmpty();
    }

    @Test
    void emptyQuery_matchesEverythingWithZeroScore() {
        MatchResult result = matcher.match("", "anything").orElseThrow();
        assertThat(result.score()).isZero();
        assertThat(result.positions()).isEmpty();
    }

    @Test
    void emptyCandidate_doesNotMatchNonEmptyQuery() {
        assertThat(matcher.match("a", "")).isEmpty();
    }

    // ── positions ─────────────────────────────────────────────────────────

    @Test
    void positions_pointToMatchedChars() {
        MatchResult result = matcher.match("gco", "git checkout").orElseThrow();
        int[] p = result.positions();
        assertThat(p).hasSize(3);
        assertThat("git checkout".charAt(p[0])).isEqualTo('g');
        assertThat("git checkout".charAt(p[1])).isEqualTo('c');
        assertThat("git checkout".charAt(p[2])).isEqualTo('o');
    }

    @Test
    void positions_areAscending() {
        int[] p = matcher.match("abc", "a_xb_yc").orElseThrow().positions();
        assertThat(p).isSorted();
    }

    @Test
    void positions_preferWordBoundaries() {
        // "ab" should align to the two boundary letters in "a-b" rather than elsewhere.
        int[] p = matcher.match("ab", "a-bb").orElseThrow().positions();
        assertThat(p[0]).isEqualTo(0);
        assertThat(p[1]).isEqualTo(2);
    }

    // ── scoring / ranking ───────────────────────────────────────────────────

    @Test
    void boundaryMatch_outranksMidWord() {
        // "app" at the start of a word beats "app" buried inside one.
        assertThat(score("app", "my-app")).isGreaterThan(score("app", "scrapple"));
    }

    @Test
    void consecutiveRun_outranksScattered() {
        assertThat(score("abc", "abcxxxx")).isGreaterThan(score("abc", "axbxcxx"));
    }

    @Test
    void prefixMatch_outranksSuffixMatch() {
        assertThat(score("co", "config")).isGreaterThan(score("co", "ranco"));
    }

    @Test
    void shorterCandidate_outranksLonger_whenAlignmentSimilar() {
        List<String> result = ranked("src", "src", "source-files-directory");
        assertThat(result).first().isEqualTo("src");
    }

    @Test
    void camelCaseHump_isRewarded() {
        // "fb" matching the F and B humps of camelCase beats a mid-word alignment.
        assertThat(score("fb", "FooBar")).isGreaterThan(score("fb", "affable"));
    }

    @Test
    void rank_dropsNonMatchesAndOrdersByScore() {
        List<String> result = ranked("cfg", "config", "configure", "haystack", "cfg");
        assertThat(result).containsExactly("cfg", "config", "configure");
        assertThat(result).doesNotContain("haystack");
    }

    @Test
    void rank_isStableForTies() {
        // Identical candidates score identically; input order must be preserved.
        List<String> result = ranked("a", "a1", "a2", "a3");
        assertThat(result).containsExactly("a1", "a2", "a3");
    }

    // ── case handling ─────────────────────────────────────────────────────

    @Test
    void smartCase_isInsensitive_whenQueryLowercase() {
        assertThat(matcher.match("gco", "Git Checkout")).isPresent();
    }

    @Test
    void smartCase_isSensitive_whenQueryHasUppercase() {
        assertThat(matcher.match("GC", "git checkout")).isEmpty();
        assertThat(matcher.match("GC", "Git Checkout")).isPresent();
    }

    @Test
    void insensitiveMode_ignoresCaseEvenWithUppercaseQuery() {
        FuzzyMatcher insensitive = new FzfV2Matcher(CaseMode.INSENSITIVE);
        assertThat(insensitive.match("GC", "git checkout")).isPresent();
    }

    @Test
    void sensitiveMode_respectsCaseEvenWithLowercaseQuery() {
        FuzzyMatcher sensitive = new FzfV2Matcher(CaseMode.SENSITIVE);
        assertThat(sensitive.match("gc", "Git Checkout")).isEmpty();
    }

    // ── robustness ──────────────────────────────────────────────────────────

    @Test
    void handlesUnicodeCandidates() {
        MatchResult result = matcher.match("caf", "café résumé").orElseThrow();
        assertThat(result.positions()).hasSize(3);
    }

    @Test
    void handlesRepeatedCharacters() {
        // "banana" is b-a-n-a-n-a, so "aaa" matches the three a's.
        assertThat(matcher.match("aaa", "banana")).isPresent();
        assertThat(matcher.match("aaaa", "banana")).isEmpty();
        assertThat(matcher.match("aaa", "aaardvark")).isPresent();
    }

    @Test
    void handlesLongCandidate() {
        String candidate = "x".repeat(5000) + "needle";
        Optional<MatchResult> result = matcher.match("needle", candidate);
        assertThat(result).isPresent();
        assertThat(result.get().positions()).hasSize(6);
    }

    @Test
    void handlesLongQuery() {
        String query = "a".repeat(200);
        String candidate = "a".repeat(200) + "tail";
        Optional<MatchResult> result = matcher.match(query, candidate);
        assertThat(result).isPresent();
        assertThat(result.get().positions()).hasSize(200);
    }

    @Test
    void handlesSurrogatePairs_withCodePointPositions() {
        // "a🍎b" — the apple emoji is one code point but two UTF-16 chars.
        MatchResult result = matcher.match("ab", "a🍎b").orElseThrow();
        assertThat(result.positions()).containsExactly(0, 2); // code-point indices
        MatchResult emoji = matcher.match("🍎", "a🍎b").orElseThrow();
        assertThat(emoji.positions()).containsExactly(1);
    }

    @Test
    void exactFullMatch_coversWholeStringConsecutively() {
        MatchResult result = matcher.match("abc", "abc").orElseThrow();
        assertThat(result.positions()).containsExactly(0, 1, 2);
    }

    @Test
    void whitespaceQuery_matchesSpaceInCandidate() {
        assertThat(matcher.match("a b", "a b c")).isPresent();
    }

    @Test
    void match_isDeterministic_acrossRepeatedCalls() {
        MatchResult first = matcher.match("gco", "git checkout").orElseThrow();
        MatchResult second = matcher.match("gco", "git checkout").orElseThrow();
        assertThat(second).isEqualTo(first);
    }

    @Test
    void singleCharQuery_prefersWordBoundaryPosition() {
        // "a" in "x_abc" — the 'a' at position 2 (after '_') is a word boundary,
        // so the algorithm should prefer matching there rather than inside a word.
        MatchResult result = matcher.match("a", "x_abc").orElseThrow();
        assertThat(result.positions()[0])
                .as("'a' should match at position 2 (word boundary after '_'), not at an earlier mid-word position")
                .isEqualTo(2);
    }

    // ── Wave 1 §5.1 — tiebreak uses codePointCount, not length ──────────────
    // This test FAILS until FuzzyMatcher.rank() uses text.codePoints().count()
    // instead of text.length() for the length tiebreak.

    @Test
    void rank_tiebreakByLength_usesCodePointCount() {
        // "ab😀" has 3 code points but UTF-16 length 4 (emoji = 2 chars).
        // "abc"  has 3 code points and  UTF-16 length 3.
        // Both have the same number of code points, so after equal score they would
        // tiebreak equally on code-point count — but if tiebreak uses UTF-16 length,
        // "abc" (length 3) incorrectly beats "ab😀" (length 4) even though code-point
        // counts are equal.
        //
        // We need a scenario where code-point counts differ but UTF-16 lengths differ
        // too, such that using the wrong metric would produce the wrong order.
        //
        // "ab😀" = 3 code points, length 4.
        // "abcd" = 4 code points, length 4.
        // With query "ab", both match. By code-point tiebreak "ab😀" (3 cp) < "abcd" (4 cp),
        // so "ab😀" should rank first (shorter by code-point count).
        // By UTF-16 tiebreak both have length 4 → stable order (implementation-defined).
        // We therefore use candidates where cp-count order and length order disagree:
        //   "ab😀"  cp=3, len=4
        //   "abc"   cp=3, len=3  → same cp as "ab😀"; this tests degenerate tiebreak too
        //
        // Better: use candidates where cp diverges from length:
        //   "a😀"   cp=2, len=3
        //   "abc"   cp=3, len=3  → cp shorter = "a😀", len equal
        // Score "a" against each with INSENSITIVE matcher so both match with equal score.
        FuzzyMatcher insensitive = new FzfV2Matcher(CaseMode.INSENSITIVE);
        // Use query "a" — matches both "a😀" (at pos 0) and "abc" (at pos 0), same score.
        // By code-point count: "a😀"=2 < "abc"=3 → "a😀" should rank first.
        // By UTF-16 length:    "a😀"=3 == "abc"=3 → stable (ambiguous).
        // Use a query that scores both candidates identically but cp-counts differ.
        //   "a😀b"  cp=3, len=4
        //   "abc"   cp=3, len=3
        // Query "ab" → both match. cp-counts equal (3) so stable; UTF-16 "abc" shorter.
        // This would pass incorrectly under both implementations. We need cp < len to differ.
        //
        // Clearest case: query "a", candidates "a😀😀" (cp=3, len=5) vs "abc" (cp=3, len=3).
        // Equal score (both match "a" at start). By code-point count both = 3, stable order.
        // That's still equal. Let's use cp=2 vs cp=3:
        //   "a😀" cp=2, len=3
        //   "abc" cp=3, len=3  → same length but different cp count
        // "a😀" has fewer code points; it should rank first by cp tiebreak.
        // If the implementation uses UTF-16 length both have length 3 → stable (wrong for cp order).
        // The test: "a😀" must appear before "abc" in rankings.
        List<String> result = insensitive.rank("a", List.of("abc", "a😀"), java.util.function.Function.identity())
                .stream().map(FuzzyMatcher.Scored::item).toList();
        assertThat(result)
                .as("'a😀' (2 code points) should rank before 'abc' (3 code points) when scores are equal")
                .containsExactly("a😀", "abc");
    }

    @Test
    void rank_emptyQuery_preservesInputOrder() {
        // Empty query must keep input order, NOT reorder by candidate length.
        List<String> result = ranked("", "zzz", "aa", "m");
        assertThat(result).containsExactly("zzz", "aa", "m");
    }

    @Test
    void everyPositionMatchesQueryCharCaseInsensitively() {
        String query = "gco";
        int[] p = matcher.match(query, "Git Checkout").orElseThrow().positions();
        for (int i = 0; i < p.length; i++) {
            char textChar = Character.toLowerCase("Git Checkout".charAt(p[i]));
            assertThat(textChar).isEqualTo(query.charAt(i));
        }
    }
}
