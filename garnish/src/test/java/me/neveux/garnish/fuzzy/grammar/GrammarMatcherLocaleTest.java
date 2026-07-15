/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.fuzzy.grammar;

import java.util.Locale;

import me.neveux.garnish.fuzzy.CaseMode;
import me.neveux.garnish.fuzzy.FzfV2Matcher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies that GrammarMatcher.fold() uses Locale.ROOT rather than the
 * default locale, so case-folding is stable regardless of the JVM locale.
 *
 * In Turkish (tr_TR), 'I'.toLowerCase() produces 'ı' (dotless-i), NOT 'i'.
 * With the default locale, an exact/prefix/suffix term like "'INSTALL" would
 * therefore fail to match "install" when the JVM runs under a Turkish locale.
 * Using Locale.ROOT guarantees ASCII case-folding regardless of environment.
 */
@DisplayName("Wave 1 — Bug Fixes")
class GrammarMatcherLocaleTest {

    @Nested
    @DisplayName("fold() uses Locale.ROOT for case-insensitive literal terms")
    class LocaleFoldBehavior {

        /**
         * Simulates a Turkish-locale JVM. In Turkish, "INSTALL".toLowerCase(Locale.default)
         * becomes "ınstall" (dotless-i), so an exact match against "install" would fail.
         * With Locale.ROOT it becomes "install" and must match.
         */
        @Test
        @DisplayName("exact term matches correctly under Turkish locale")
        void exactTerm_matchesUnderTurkishLocale() {
            Locale original = Locale.getDefault();
            try {
                Locale.setDefault(Locale.of("tr", "TR"));
                // Use INSENSITIVE so uppercase I is always folded — this is the Turkish trap:
                // 'I'.toLowerCase(Locale.of("tr","TR")) → 'ı' (dotless-i), not 'i'.
                // Locale.ROOT must be used to guarantee correct ASCII folding.
                GrammarMatcher matcher = new GrammarMatcher(new FzfV2Matcher(), CaseMode.INSENSITIVE);
                assertThat(matcher.match("'INSTALL", "install"))
                        .as("exact term 'INSTALL must match 'install' under Turkish locale")
                        .isPresent();
            } finally {
                Locale.setDefault(original);
            }
        }

        @Test
        @DisplayName("prefix term matches correctly under Turkish locale")
        void prefixTerm_matchesUnderTurkishLocale() {
            Locale original = Locale.getDefault();
            try {
                Locale.setDefault(Locale.of("tr", "TR"));
                GrammarMatcher matcher = new GrammarMatcher(new FzfV2Matcher(), CaseMode.INSENSITIVE);
                assertThat(matcher.match("^INSTALL", "install-plugin"))
                        .as("prefix term ^INSTALL must match 'install-plugin' under Turkish locale")
                        .isPresent();
            } finally {
                Locale.setDefault(original);
            }
        }

        @Test
        @DisplayName("suffix term matches correctly under Turkish locale")
        void suffixTerm_matchesUnderTurkishLocale() {
            Locale original = Locale.getDefault();
            try {
                Locale.setDefault(Locale.of("tr", "TR"));
                GrammarMatcher matcher = new GrammarMatcher(new FzfV2Matcher(), CaseMode.INSENSITIVE);
                assertThat(matcher.match("INSTALL$", "plugin-install"))
                        .as("suffix term INSTALL$ must match 'plugin-install' under Turkish locale")
                        .isPresent();
            } finally {
                Locale.setDefault(original);
            }
        }
    }
}
