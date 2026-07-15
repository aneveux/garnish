/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.fuzzy.grammar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import me.neveux.garnish.fuzzy.CaseMode;
import me.neveux.garnish.fuzzy.FuzzyMatcher;
import me.neveux.garnish.fuzzy.MatchResult;

/**
 * A {@link FuzzyMatcher} that adds fzf's query grammar on top of another matcher.
 * <p>
 * The query is parsed into AND-ed groups of OR-ed {@link Term}s. A candidate matches
 * only when every AND group has at least one satisfied alternative and no negated term
 * matches. The score is the sum of the best alternative score in each positive group;
 * highlight positions are the union across all positive terms.
 * <p>
 * Fuzzy terms delegate to the wrapped matcher (fzf v2 by default). Exact, prefix, and
 * suffix terms are matched directly with smart-case substring tests. Instances are
 * immutable and thread-safe when the wrapped matcher is.
 */
public final class GrammarMatcher implements FuzzyMatcher {

    private final FuzzyMatcher fuzzy;
    private final QueryParser parser;
    private final CaseMode caseMode;

    /**
     * Creates a grammar matcher delegating fuzzy terms to {@code fuzzy}.
     *
     * @param fuzzy    the matcher used for bare (fuzzy) terms
     * @param caseMode case mode for the literal exact/prefix/suffix terms
     */
    public GrammarMatcher(FuzzyMatcher fuzzy, CaseMode caseMode) {
        this.fuzzy = fuzzy;
        this.parser = new QueryParser();
        this.caseMode = caseMode != null ? caseMode : CaseMode.SMART;
    }

    @Override
    public Optional<MatchResult> match(String query, String candidate) {
        List<List<Term>> groups = parser.parse(query);
        if (groups.isEmpty()) {
            return Optional.of(MatchResult.of(0));
        }

        int totalScore = 0;
        List<int[]> positionSets = new ArrayList<>();
        for (List<Term> group : groups) {
            GroupOutcome outcome = matchGroup(group, candidate);
            if (!outcome.matched) {
                return Optional.empty();
            }
            totalScore += outcome.score;
            if (outcome.positions.length > 0) {
                positionSets.add(outcome.positions);
            }
        }
        return Optional.of(new MatchResult(totalScore, mergePositions(positionSets)));
    }

    private GroupOutcome matchGroup(List<Term> group, String candidate) {
        int bestScore = Integer.MIN_VALUE;
        int[] bestPositions = new int[0];
        boolean matched = false;
        for (Term term : group) {
            Optional<MatchResult> result = matchTerm(term, candidate);
            if (result.isEmpty()) {
                continue;
            }
            matched = true;
            MatchResult r = result.get();
            if (r.score() > bestScore) {
                bestScore = r.score();
                bestPositions = r.positions();
            }
        }
        return matched
                ? new GroupOutcome(true, bestScore, bestPositions)
                : new GroupOutcome(false, 0, bestPositions);
    }

    private Optional<MatchResult> matchTerm(Term term, String candidate) {
        return switch (term) {
            case Term.Fuzzy f -> fuzzy.match(f.pattern(), candidate);
            case Term.Exact e -> exact(e.pattern(), candidate);
            case Term.Prefix p -> prefix(p.pattern(), candidate);
            case Term.Suffix s -> suffix(s.pattern(), candidate);
            case Term.Negate n -> matchTerm(n.inner(), candidate).isPresent()
                    ? Optional.empty()
                    : Optional.of(MatchResult.of(0));
        };
    }

    private Optional<MatchResult> exact(String pattern, String candidate) {
        String foldedC = fold(candidate, pattern);
        String foldedP = fold(pattern, pattern);
        int idx = foldedC.indexOf(foldedP);
        if (idx < 0) return Optional.empty();
        int cpStart = foldedC.codePointCount(0, idx);
        int cpLen = foldedC.codePointCount(idx, idx + foldedP.length());
        int[] positions = new int[cpLen];
        for (int i = 0; i < cpLen; i++) positions[i] = cpStart + i;
        return Optional.of(new MatchResult(FuzzyMatcher.SCORE_PER_CHAR * cpLen, positions));
    }

    private Optional<MatchResult> prefix(String pattern, String candidate) {
        String foldedC = fold(candidate, pattern);
        String foldedP = fold(pattern, pattern);
        if (!foldedC.startsWith(foldedP)) return Optional.empty();
        int cpLen = foldedC.codePointCount(0, foldedP.length());
        int[] positions = new int[cpLen];
        for (int i = 0; i < cpLen; i++) positions[i] = i;
        return Optional.of(new MatchResult(FuzzyMatcher.SCORE_PER_CHAR * cpLen, positions));
    }

    private Optional<MatchResult> suffix(String pattern, String candidate) {
        String foldedC = fold(candidate, pattern);
        String foldedP = fold(pattern, pattern);
        if (!foldedC.endsWith(foldedP)) return Optional.empty();
        int startChar = foldedC.length() - foldedP.length();
        int cpStart = foldedC.codePointCount(0, startChar);
        int cpLen = foldedC.codePointCount(startChar, foldedC.length());
        int[] positions = new int[cpLen];
        for (int i = 0; i < cpLen; i++) positions[i] = cpStart + i;
        return Optional.of(new MatchResult(FuzzyMatcher.SCORE_PER_CHAR * cpLen, positions));
    }

    private String fold(String s, String pattern) {
        return caseMode.isCaseSensitive(pattern) ? s : s.toLowerCase(Locale.ROOT);
    }

    private static int[] mergePositions(List<int[]> sets) {
        if (sets.isEmpty()) {
            return new int[0];
        }
        if (sets.size() == 1) {
            int[] only = sets.get(0).clone();
            Arrays.sort(only);
            return dedup(only);
        }
        int total = sets.stream().mapToInt(a -> a.length).sum();
        int[] all = new int[total];
        int offset = 0;
        for (int[] set : sets) {
            System.arraycopy(set, 0, all, offset, set.length);
            offset += set.length;
        }
        Arrays.sort(all);
        return dedup(all);
    }

    private static int[] dedup(int[] sorted) {
        int n = 0;
        for (int i = 0; i < sorted.length; i++) {
            if (i == 0 || sorted[i] != sorted[i - 1]) {
                sorted[n++] = sorted[i];
            }
        }
        return n == sorted.length ? sorted : Arrays.copyOf(sorted, n);
    }

    private record GroupOutcome(boolean matched, int score, int[] positions) { }
}
