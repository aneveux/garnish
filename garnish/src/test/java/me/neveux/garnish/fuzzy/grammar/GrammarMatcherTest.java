/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.fuzzy.grammar;

import me.neveux.garnish.fuzzy.CaseMode;
import me.neveux.garnish.fuzzy.FuzzyMatcher;
import me.neveux.garnish.fuzzy.FzfV2Matcher;
import me.neveux.garnish.fuzzy.MatchResult;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GrammarMatcherTest {

    private final GrammarMatcher matcher = new GrammarMatcher(new FzfV2Matcher(), CaseMode.SMART);

    private boolean matches(String query, String candidate) {
        return matcher.match(query, candidate).isPresent();
    }

    // ── AND / OR ──────────────────────────────────────────────────────────

    @Test
    void andTerms_allMustMatch() {
        assertThat(matches("git checkout", "git checkout")).isTrue();
        assertThat(matches("git zzz", "git checkout")).isFalse();
    }

    @Test
    void orTerms_anyMayMatch() {
        assertThat(matches("config | checkout", "git checkout")).isTrue();
        assertThat(matches("config | rebase", "git checkout")).isFalse();
    }

    // ── operators ───────────────────────────────────────────────────────────

    @Test
    void exactTerm_requiresSubstring() {
        assertThat(matches("'check", "git checkout")).isTrue();
        assertThat(matches("'chk", "git checkout")).isFalse();
    }

    @Test
    void prefixTerm_anchorsToStart() {
        assertThat(matches("^git", "git checkout")).isTrue();
        assertThat(matches("^checkout", "git checkout")).isFalse();
    }

    @Test
    void suffixTerm_anchorsToEnd() {
        assertThat(matches("out$", "git checkout")).isTrue();
        assertThat(matches("git$", "git checkout")).isFalse();
    }

    @Test
    void negateTerm_invertsMatch() {
        assertThat(matches("!test", "git checkout")).isTrue();
        assertThat(matches("!check", "git checkout")).isFalse();
    }

    @Test
    void combinedOperators_areAnded() {
        assertThat(matches("^git !amend out$", "git checkout")).isTrue();
        assertThat(matches("^git !amend out$", "git commit --amend")).isFalse();
    }

    // ── empty / scoring / positions ──────────────────────────────────────────

    @Test
    void emptyQuery_matchesEverythingWithZeroScore() {
        MatchResult result = matcher.match("", "anything").orElseThrow();
        assertThat(result.score()).isZero();
        assertThat(result.positions()).isEmpty();
    }

    @Test
    void positions_areUnionedAcrossTerms_sortedAndDeduped() {
        int[] positions = matcher.match("^git out$", "git checkout").orElseThrow().positions();
        assertThat(positions).containsExactly(0, 1, 2, 9, 10, 11);
    }

    @Test
    void score_sumsAcrossAndGroups() {
        int single = matcher.match("^git", "git checkout").orElseThrow().score();
        int both = matcher.match("^git out$", "git checkout").orElseThrow().score();
        assertThat(both).isGreaterThan(single);
    }

    // ── case handling ─────────────────────────────────────────────────────

    @Test
    void exactTerm_isSmartCase() {
        assertThat(matches("'Check", "git checkout")).isFalse();
        assertThat(matches("'check", "git Checkout")).isTrue();
    }

    @Test
    void delegatesFuzzyTermsToWrappedMatcher() {
        FuzzyMatcher delegate = new FzfV2Matcher(CaseMode.INSENSITIVE);
        GrammarMatcher insensitive = new GrammarMatcher(delegate, CaseMode.INSENSITIVE);
        assertThat(insensitive.match("GCO", "git checkout")).isPresent();
    }

    @Test
    void unicodeExact_positionsAreCodePointIndices() {
        // "café" has 4 code points (c=0, a=1, f=2, é=3); matching 'fé anchors at positions 2,3
        int[] positions = matcher.match("'fé", "café").orElseThrow().positions();
        assertThat(positions).containsExactly(2, 3);
    }

    // ── Wave 1 §1.1 — SMART case fix: isCaseSensitive vs isMixedCase ─────────
    // Tests marked "FAILS §1.1" will FAIL until GrammarMatcher.fold() replaces
    // isMixedCase(pattern) with caseMode.isCaseSensitive(pattern).
    //
    // The bug: isMixedCase("CHECK") = false (no lowercase) → folds to lowercase → matches.
    // Correct:  SMART.isCaseSensitive("CHECK") = true (has uppercase) → case-sensitive → no match.

    @Test
    @DisplayName("exact term is case-sensitive when CaseMode.SENSITIVE")
    void exactTerm_isCaseSensitive_whenSensitiveMode() {
        // Tests SENSITIVE mode — this passes without the §1.1 fix because SENSITIVE already works.
        GrammarMatcher sensitive = new GrammarMatcher(new FzfV2Matcher(), CaseMode.SENSITIVE);
        assertThat(sensitive.match("'Check", "checkout"))
                .as("SENSITIVE mode: 'Check must not match 'checkout'")
                .isEmpty();
    }

    @Test
    @DisplayName("exact term is case-insensitive when CaseMode.INSENSITIVE")
    void exactTerm_isInsensitive_whenInsensitiveMode() {
        // Tests INSENSITIVE mode — this passes without the §1.1 fix because INSENSITIVE works.
        GrammarMatcher insensitive = new GrammarMatcher(new FzfV2Matcher(), CaseMode.INSENSITIVE);
        assertThat(insensitive.match("'CHECK", "checkout"))
                .as("INSENSITIVE mode: 'CHECK must match 'checkout'")
                .isPresent();
    }

    @Test
    @DisplayName("SMART mode: all-uppercase exact pattern 'CHECK must NOT match lowercase 'checkout' [FAILS §1.1]")
    void prefixTerm_respectsCaseSensitiveMode() {
        // FAILS until §1.1: isMixedCase("CHECK") = false → folds to lowercase → incorrectly matches.
        // After fix: SMART.isCaseSensitive("CHECK") = true → stays uppercase → no match.
        // Using the default SMART matcher created in setUp.
        assertThat(matcher.match("'CHECK", "checkout"))
                .as("SMART mode: all-uppercase 'CHECK must NOT match 'checkout' (has uppercase → case-sensitive)")
                .isEmpty();
    }

    @Test
    @DisplayName("SMART mode: all-uppercase prefix ^GIT must NOT match lowercase 'git checkout' [FAILS §1.1]")
    void suffixTerm_respectsInsensitiveMode() {
        // FAILS until §1.1: isMixedCase("GIT") = false → folds to lowercase → incorrectly matches.
        // After fix: SMART.isCaseSensitive("GIT") = true → stays uppercase → no match.
        assertThat(matcher.match("^GIT", "git checkout"))
                .as("SMART mode: all-uppercase ^GIT must NOT match 'git checkout' (has uppercase → case-sensitive)")
                .isEmpty();
    }

    // ── dedup positions ───────────────────────────────────────────────────────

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

    // ── negated prefix ────────────────────────────────────────────────────────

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
