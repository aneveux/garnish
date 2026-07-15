/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.fuzzy.grammar;

import java.util.ArrayList;
import java.util.List;

/**
 * Parses an fzf-style query string into AND-of-OR groups of {@link Term}s.
 * <p>
 * The query is split on whitespace into AND-ed tokens; a bare {@code |} token joins
 * the previous and next token into the same OR group. Each token's prefix/suffix
 * selects its matching mode ({@code '} exact, {@code ^} prefix, {@code $} suffix,
 * {@code !} negate). A backslash escapes a leading operator or an embedded space.
 *
 * <pre>{@code
 * "^src foo$ !test 'exact a | b"
 *   => [[Prefix(src)], [Suffix(foo)], [Negate(Fuzzy(test))], [Exact(exact)], [Fuzzy(a), Fuzzy(b)]]
 * }</pre>
 */
public final class QueryParser {

    /**
     * Parses a query into AND groups; each group is a non-empty list of OR alternatives.
     *
     * @param query the raw query text
     * @return the parsed groups; empty when the query has no actionable terms
     */
    public List<List<Term>> parse(String query) {
        List<List<Term>> groups = new ArrayList<>();
        List<String> tokens = tokenize(query);

        boolean orPending = false;
        for (String token : tokens) {
            if (token.equals("|")) {
                orPending = !groups.isEmpty();
                continue;
            }
            Term term = toTerm(token);
            if (term == null) {
                orPending = false;
                continue;
            }
            if (orPending) {
                groups.get(groups.size() - 1).add(term);
            } else {
                List<Term> group = new ArrayList<>();
                group.add(term);
                groups.add(group);
            }
            orPending = false;
        }
        return groups;
    }

    private static List<String> tokenize(String query) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean escaped = false;
        for (int i = 0; i < query.length(); i++) {
            char ch = query.charAt(i);
            if (escaped) {
                current.append(ch);
                escaped = false;
            } else if (ch == '\\') {
                current.append(ch);
                escaped = true;
            } else if (Character.isWhitespace(ch)) {
                if (current.length() > 0) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(ch);
            }
        }
        if (current.length() > 0) {
            tokens.add(current.toString());
        }
        return tokens;
    }

    private static Term toTerm(String token) {
        boolean negate = false;
        String body = token;
        if (body.startsWith("!")) {
            negate = true;
            body = body.substring(1);
        }

        Term term = toBareTerm(body);
        if (term == null) {
            return null;
        }
        return negate ? new Term.Negate(term) : term;
    }

    private static Term toBareTerm(String body) {
        if (body.startsWith("'")) {
            String p = unescape(body.substring(1));
            return p.isEmpty() ? null : new Term.Exact(p);
        }
        boolean prefix = body.startsWith("^");
        boolean suffix = body.endsWith("$") && (countTrailingBackslashes(body, body.length() - 1) % 2 == 0);
        if (prefix && suffix) {
            String p = unescape(body.substring(1, body.length() - 1));
            return p.isEmpty() ? null : new Term.Exact(p);
        }
        if (prefix) {
            String p = unescape(body.substring(1));
            return p.isEmpty() ? null : new Term.Prefix(p);
        }
        if (suffix) {
            String p = unescape(body.substring(0, body.length() - 1));
            return p.isEmpty() ? null : new Term.Suffix(p);
        }
        String p = unescape(body);
        return p.isEmpty() ? null : new Term.Fuzzy(p);
    }

    private static int countTrailingBackslashes(String s, int pos) {
        int count = 0;
        for (int i = pos - 1; i >= 0 && s.charAt(i) == '\\'; i--) {
            count++;
        }
        return count;
    }

    private static String unescape(String s) {
        if (s.indexOf('\\') < 0) {
            return s;
        }
        StringBuilder out = new StringBuilder(s.length());
        boolean escaped = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (escaped) {
                out.append(ch);
                escaped = false;
            } else if (ch == '\\') {
                escaped = true;
            } else {
                out.append(ch);
            }
        }
        return out.toString();
    }
}
