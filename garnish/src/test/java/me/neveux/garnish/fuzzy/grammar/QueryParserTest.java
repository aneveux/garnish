/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.fuzzy.grammar;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("QueryParser")
class QueryParserTest {

    private final QueryParser parser = new QueryParser();

    @Test
    @DisplayName("empty string returns no groups")
    void parse_emptyString_returnsNoGroups() {
        assertThat(parser.parse("")).isEmpty();
        assertThat(parser.parse("   ")).isEmpty();
    }

    @Test
    @DisplayName("bare token returns a single Fuzzy term")
    void parse_bareToken_returnsFuzzyTerm() {
        List<List<Term>> groups = parser.parse("foo");
        assertThat(groups).hasSize(1);
        assertThat(groups.get(0)).singleElement().isInstanceOf(Term.Fuzzy.class);
        assertThat(groups.get(0).get(0).pattern()).isEqualTo("foo");
    }

    @Test
    @DisplayName("^foo produces a Prefix term with pattern 'foo'")
    void parse_prefixOperator_returnsPrefixTerm() {
        Term term = parser.parse("^foo").get(0).get(0);
        assertThat(term).isInstanceOf(Term.Prefix.class);
        assertThat(term.pattern()).isEqualTo("foo");
    }

    @Test
    @DisplayName("foo$ produces a Suffix term with pattern 'foo'")
    void parse_suffixOperator_returnsSuffixTerm() {
        Term term = parser.parse("foo$").get(0).get(0);
        assertThat(term).isInstanceOf(Term.Suffix.class);
        assertThat(term.pattern()).isEqualTo("foo");
    }

    @Test
    @DisplayName("^foo$ produces an Exact term with pattern 'foo'")
    void parse_prefixAndSuffix_returnsExactTerm() {
        Term term = parser.parse("^foo$").get(0).get(0);
        assertThat(term).isInstanceOf(Term.Exact.class);
        assertThat(term.pattern()).isEqualTo("foo");
    }

    @Test
    @DisplayName("'foo produces an Exact term via quote operator")
    void parse_quoteOperator_returnsExactTerm() {
        Term term = parser.parse("'foo").get(0).get(0);
        assertThat(term).isInstanceOf(Term.Exact.class);
        assertThat(term.pattern()).isEqualTo("foo");
    }

    @Test
    @DisplayName("!foo produces a Negate term wrapping a Fuzzy inner term")
    void parse_negateOperator_returnsNegateTerm() {
        Term term = parser.parse("!foo").get(0).get(0);
        assertThat(term).isInstanceOf(Term.Negate.class);
        assertThat(((Term.Negate) term).inner()).isInstanceOf(Term.Fuzzy.class);
        assertThat(term.pattern()).isEqualTo("foo");
    }

    @Test
    @DisplayName("a | b joins both terms into one OR group")
    void parse_pipeJoinsTermsIntoOrGroup() {
        List<List<Term>> groups = parser.parse("a | b");
        assertThat(groups).hasSize(1);
        assertThat(groups.get(0)).hasSize(2);
        assertThat(groups.get(0).get(0).pattern()).isEqualTo("a");
        assertThat(groups.get(0).get(1).pattern()).isEqualTo("b");
    }

    @Test
    @DisplayName("space between tokens creates AND groups")
    void parse_spaceIsAnd() {
        List<List<Term>> groups = parser.parse("foo bar");
        assertThat(groups).hasSize(2);
    }

    @Test
    @DisplayName("backslash before ^ keeps it as a literal character, not a prefix operator")
    void parse_backslashEscapesOperators() {
        Term term = parser.parse("\\^not-prefix").get(0).get(0);
        assertThat(term).isInstanceOf(Term.Fuzzy.class);
        assertThat(term.pattern()).isEqualTo("^not-prefix");
    }

    @Test
    @DisplayName("trailing bare pipe is ignored")
    void parse_barePipe_isIgnored() {
        List<List<Term>> groups = parser.parse("foo |");
        assertThat(groups).hasSize(1);
        assertThat(groups.get(0)).hasSize(1);
    }

    @Test
    @DisplayName("leading bare pipe is ignored")
    void parse_leadingPipe_isIgnored() {
        assertThat(parser.parse("| foo")).hasSize(1);
    }

    @Nested
    @DisplayName("double-negate and compound queries")
    class AdvancedCases {

        @Test
        @DisplayName("!!foo produces Negate wrapping Fuzzy — parser only strips one leading !")
        void parse_doubleNegate() {
            // The parser peels one leading ! and delegates the rest to toBareTerm,
            // which has no ! handling: inner becomes Fuzzy("!foo"), not a second Negate.
            Term term = parser.parse("!!foo").get(0).get(0);
            assertThat(term).isInstanceOf(Term.Negate.class);
            Term inner = ((Term.Negate) term).inner();
            assertThat(inner).isInstanceOf(Term.Fuzzy.class);
            assertThat(inner.pattern()).isEqualTo("!foo");
        }

        @Test
        @DisplayName("compound query ^src foo$ !test produces three AND groups")
        void parse_compoundQuery() {
            List<List<Term>> groups = parser.parse("^src foo$ !test");
            assertThat(groups).hasSize(3);
            assertThat(groups.get(0).get(0)).isInstanceOf(Term.Prefix.class);
            assertThat(groups.get(1).get(0)).isInstanceOf(Term.Suffix.class);
            assertThat(groups.get(2).get(0)).isInstanceOf(Term.Negate.class);
        }

        @Test
        @DisplayName("escaped space keeps both words in one token")
        void parse_escapedSpace_staysInOneToken() {
            List<List<Term>> groups = parser.parse("foo\\ bar");
            assertThat(groups).hasSize(1);
            assertThat(groups.get(0).get(0).pattern()).isEqualTo("foo bar");
        }

        // ── Wave 1 §1.3 — backslash counting fix ─────────────────────────────
        // These tests FAIL until QueryParser.toBareTerm() replaces
        // body.endsWith("\\$") with a countTrailingBackslashes helper:
        // odd count → escaped (suppress suffix); even count → $ is real suffix.

        @Test
        @DisplayName("foo\\$ is a Fuzzy term with pattern 'foo$' (single backslash escapes $)")
        void parse_escapedDollar_preventsBeingSuffix() {
            // "foo\$" — one backslash before $ → $ is escaped → Fuzzy("foo$"), NOT Suffix
            Term term = parser.parse("foo\\$").get(0).get(0);
            assertThat(term)
                    .as("single backslash before $ must produce a Fuzzy term, not Suffix")
                    .isInstanceOf(Term.Fuzzy.class);
            assertThat(term.pattern())
                    .as("pattern must contain the literal $ after unescape")
                    .isEqualTo("foo$");
        }

        @Test
        @DisplayName("foo\\\\$ is a Suffix term with pattern 'foo\\' (even backslashes → $ is real anchor)")
        void parse_doubleBackslashThenDollar_isSuffix() {
            // "foo\\$" — two backslashes then $ → even count → $ is real suffix anchor
            // The two backslashes unescape to one literal backslash: pattern = "foo\"
            Term term = parser.parse("foo\\\\$").get(0).get(0);
            assertThat(term)
                    .as("even number of backslashes before $ must produce a Suffix term")
                    .isInstanceOf(Term.Suffix.class);
            assertThat(term.pattern())
                    .as("pattern must be 'foo\\' (two backslashes unescape to one)")
                    .isEqualTo("foo\\");
        }
    }
}
