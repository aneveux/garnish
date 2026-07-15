/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.fuzzy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("CaseMode")
class CaseModeTest {

    @Nested
    @DisplayName("SMART")
    class Smart {

        @Test
        @DisplayName("is case-insensitive when query is all lowercase")
        void smart_isInsensitive_whenAllLowercase() {
            assertThat(CaseMode.SMART.isCaseSensitive("foo")).isFalse();
        }

        @Test
        @DisplayName("is case-sensitive when query contains any uppercase ASCII letter")
        void smart_isSensitive_whenAnyUppercase() {
            assertThat(CaseMode.SMART.isCaseSensitive("Foo"))
                    .as("'Foo' has uppercase → sensitive")
                    .isTrue();
            assertThat(CaseMode.SMART.isCaseSensitive("FOO"))
                    .as("'FOO' all uppercase → sensitive")
                    .isTrue();
            assertThat(CaseMode.SMART.isCaseSensitive("fOO"))
                    .as("'fOO' mixed → sensitive")
                    .isTrue();
        }

        @Test
        @DisplayName("is case-sensitive when query contains non-Latin uppercase (Ü, Ñ)")
        void smart_isSensitive_withNonLatinUppercase() {
            assertThat(CaseMode.SMART.isCaseSensitive("Ü"))
                    .as("U+00DC Latin capital U with diaeresis → sensitive")
                    .isTrue();
            assertThat(CaseMode.SMART.isCaseSensitive("Ñ"))
                    .as("U+00D1 Latin capital N with tilde → sensitive")
                    .isTrue();
        }

        @Test
        @DisplayName("is case-insensitive for an empty query")
        void smart_emptyQuery_isInsensitive() {
            assertThat(CaseMode.SMART.isCaseSensitive("")).isFalse();
        }
    }

    @Nested
    @DisplayName("SENSITIVE")
    class Sensitive {

        @Test
        @DisplayName("always returns true regardless of query content")
        void sensitive_alwaysTrue() {
            assertThat(CaseMode.SENSITIVE.isCaseSensitive("any")).isTrue();
            assertThat(CaseMode.SENSITIVE.isCaseSensitive("ANY")).isTrue();
            assertThat(CaseMode.SENSITIVE.isCaseSensitive("")).isTrue();
        }
    }

    @Nested
    @DisplayName("INSENSITIVE")
    class Insensitive {

        @Test
        @DisplayName("always returns false regardless of query content")
        void insensitive_alwaysFalse() {
            assertThat(CaseMode.INSENSITIVE.isCaseSensitive("ANY")).isFalse();
            assertThat(CaseMode.INSENSITIVE.isCaseSensitive("any")).isFalse();
            assertThat(CaseMode.INSENSITIVE.isCaseSensitive("")).isFalse();
        }
    }
}
