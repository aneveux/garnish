/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.fuzzy.grammar;

/**
 * A single term in an fzf-style query.
 *
 * <p>fzf splits a query on spaces into AND-ed terms; a {@code |} joins terms into an OR group. Each
 * term carries a matching mode:
 *
 * <ul>
 *   <li>{@link Fuzzy} — fuzzy subsequence match (the default, bare token)
 *   <li>{@link Exact} — exact substring, prefixed with {@code '}
 *   <li>{@link Prefix} — anchored to the start, prefixed with {@code ^}
 *   <li>{@link Suffix} — anchored to the end, suffixed with {@code $}
 *   <li>{@link Negate} — inverts an inner term, prefixed with {@code !}
 * </ul>
 */
public sealed interface Term permits Term.Fuzzy, Term.Exact, Term.Prefix, Term.Suffix, Term.Negate {

  /** {@return the literal pattern this term matches against (empty for {@link Negate})} */
  String pattern();

  /**
   * A fuzzy subsequence term.
   *
   * @param pattern the literal pattern matched as a subsequence
   */
  record Fuzzy(String pattern) implements Term {}

  /**
   * An exact-substring term ({@code 'foo}).
   *
   * @param pattern the literal substring to match
   */
  record Exact(String pattern) implements Term {}

  /**
   * A prefix-anchored term ({@code ^foo}).
   *
   * @param pattern the literal prefix to match
   */
  record Prefix(String pattern) implements Term {}

  /**
   * A suffix-anchored term ({@code foo$}).
   *
   * @param pattern the literal suffix to match
   */
  record Suffix(String pattern) implements Term {}

  /**
   * A negated term ({@code !foo}): the candidate must NOT match {@code inner}. Contributes no score
   * and no highlight positions.
   *
   * @param inner the term whose match is inverted
   */
  record Negate(Term inner) implements Term {
    @Override
    public String pattern() {
      return inner.pattern();
    }
  }
}
