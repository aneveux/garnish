/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package dev.uilab.garnish.fuzzy;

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
    void everyPositionMatchesQueryCharCaseInsensitively() {
        String query = "gco";
        int[] p = matcher.match(query, "Git Checkout").orElseThrow().positions();
        for (int i = 0; i < p.length; i++) {
            char textChar = Character.toLowerCase("Git Checkout".charAt(p[i]));
            assertThat(textChar).isEqualTo(query.charAt(i));
        }
    }
}
