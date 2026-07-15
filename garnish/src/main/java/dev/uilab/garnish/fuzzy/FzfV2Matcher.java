/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package dev.uilab.garnish.fuzzy;

import java.util.Optional;

import static dev.uilab.garnish.fuzzy.Scoring.BONUS_BOUNDARY;
import static dev.uilab.garnish.fuzzy.Scoring.BONUS_CONSECUTIVE;
import static dev.uilab.garnish.fuzzy.Scoring.BONUS_FIRST_CHAR_MULTIPLIER;
import static dev.uilab.garnish.fuzzy.Scoring.CHAR_WHITE;
import static dev.uilab.garnish.fuzzy.Scoring.SCORE_GAP_EXTENSION;
import static dev.uilab.garnish.fuzzy.Scoring.SCORE_GAP_START;
import static dev.uilab.garnish.fuzzy.Scoring.SCORE_MATCH;
import static dev.uilab.garnish.fuzzy.Scoring.bonusFor;
import static dev.uilab.garnish.fuzzy.Scoring.charClass;

/**
 * A clean-room port of fzf's {@code FuzzyMatchV2} algorithm.
 * <p>
 * Scores an alignment of the query as a subsequence of the candidate using a
 * Smith-Waterman-style dynamic program with affine gap penalties: a base reward
 * per matched character, boundary and camelCase bonuses, rewards for consecutive
 * matches, and increasing penalties for longer gaps. The alignment that maximizes
 * the score is chosen, and its matched positions are recovered by backtracking.
 * <p>
 * {@code H[i][j]} is the best score for aligning {@code pattern[0..i]} such that
 * {@code pattern[i]} matches at {@code text[j]}. Within each row a running maximum
 * {@code R} carries the best gapped predecessor, giving O(query × candidate) time.
 * <p>
 * Consecutive runs are re-based to the boundary bonus of the run's first character and
 * boundaries are graded (whitespace &gt; delimiter &gt; other non-word), matching upstream
 * fzf so rankings agree exactly on the golden corpus. Instances are immutable and
 * thread-safe.
 * <p>
 * Matching operates on Unicode code points, so candidates containing characters
 * outside the Basic Multilingual Plane (emoji, supplementary CJK) match correctly
 * and {@link MatchResult#positions()} index code points, not UTF-16 {@code char}
 * offsets. Decomposed combining sequences are still treated as separate code points.
 */
public final class FzfV2Matcher implements FuzzyMatcher {

    private static final int NEG_INF = Integer.MIN_VALUE / 2;

    private final CaseMode caseMode;

    /** Creates a matcher with {@link CaseMode#SMART smart-case} matching. */
    public FzfV2Matcher() {
        this(CaseMode.SMART);
    }

    /**
     * Creates a matcher with the given case mode.
     *
     * @param caseMode how character case is compared
     */
    public FzfV2Matcher(CaseMode caseMode) {
        this.caseMode = caseMode;
    }

    @Override
    public Optional<MatchResult> match(String query, String candidate) {
        if (query.isEmpty()) {
            return Optional.of(MatchResult.of(0));
        }

        boolean caseSensitive = caseMode.isCaseSensitive(query);
        int[] text = candidate.codePoints().toArray();
        int[] pattern = prepareQuery(query, caseSensitive);
        int n = text.length;
        int m = pattern.length;

        // Covers empty candidate (n == 0) and over-long queries in one code-point check.
        if (m > n) {
            return Optional.empty();
        }

        // Cheap reject: bail unless the query is a subsequence of the candidate.
        if (!isSubsequence(text, pattern, caseSensitive)) {
            return Optional.empty();
        }

        int[] bonus = computeBonuses(text);

        int[][] h = new int[m][n];      // h[i][j]: best score with pattern[i] matched at text[j]
        int[][] back = new int[m][n];   // predecessor column in row i-1 (or -1 for row 0)
        int[][] c = new int[m][n];      // c[i][j]: length of the consecutive-match run ending at (i,j)

        int bestScore = NEG_INF;
        int bestCol = -1;

        for (int i = 0; i < m; i++) {
            int pc = pattern[i];
            int[] row = h[i];
            int[] rowBack = back[i];
            int[] rowConsec = c[i];
            int[] prevRow = i > 0 ? h[i - 1] : null;
            int[] prevConsec = i > 0 ? c[i - 1] : null;

            // Running best gapped predecessor: r = max over k<=j-2 of prevRow[k] adjusted
            // by gap extension, so that adding SCORE_GAP_START yields the affine penalty.
            int r = NEG_INF;
            int rCol = -1;

            for (int j = 0; j < n; j++) {
                boolean matched = matches(text[j], pc, caseSensitive);

                if (!matched) {
                    row[j] = NEG_INF;
                    rowBack[j] = -1;
                    rowConsec[j] = 0;
                } else if (i == 0) {
                    row[j] = SCORE_MATCH + bonus[j] * BONUS_FIRST_CHAR_MULTIPLIER;
                    rowBack[j] = -1;
                    rowConsec[j] = 1;
                } else {
                    int best = NEG_INF;
                    int bestBack = -1;
                    int bestConsec = 1;

                    // Consecutive: pattern[i-1] matched at j-1 (no gap). Re-base the run's
                    // bonus to its first character so an entire adjacent run inherits the
                    // boundary bonus where it began (faithful fzf v2 behavior).
                    if (j >= 1 && prevRow[j - 1] > NEG_INF) {
                        int consec = prevConsec[j - 1] + 1;
                        int firstBonus = bonus[j - consec + 1];
                        int b;
                        if (bonus[j] >= BONUS_BOUNDARY && bonus[j] > firstBonus) {
                            // A stronger boundary at j restarts the run here.
                            consec = 1;
                            b = bonus[j];
                        } else {
                            b = Math.max(Math.max(bonus[j], firstBonus), BONUS_CONSECUTIVE);
                        }
                        int cand = prevRow[j - 1] + SCORE_MATCH + b;
                        if (cand > best) {
                            best = cand;
                            bestBack = j - 1;
                            bestConsec = consec;
                        }
                    }

                    // Gap: pattern[i-1] matched at some k <= j-2, with a gap before j.
                    if (r > NEG_INF) {
                        int cand = r + SCORE_GAP_START + SCORE_MATCH + bonus[j];
                        if (cand > best) {
                            best = cand;
                            bestBack = rCol;
                            bestConsec = 1;
                        }
                    }

                    row[j] = best;
                    rowBack[j] = bestBack;
                    rowConsec[j] = best > NEG_INF ? bestConsec : 0;
                }

                // Advance the running gap predecessor to represent R(j+1):
                //   R(j+1) = max(R(j) + GAP_EXTENSION, prevRow[j-1]).
                if (i > 0 && j >= 1) {
                    int extended = r > NEG_INF ? r + SCORE_GAP_EXTENSION : NEG_INF;
                    int opened = prevRow[j - 1];
                    if (opened >= extended) {
                        r = opened;
                        rCol = j - 1;
                    } else {
                        r = extended;
                    }
                }

                if (i == m - 1 && row[j] > bestScore) {
                    bestScore = row[j];
                    bestCol = j;
                }
            }
        }

        if (bestCol < 0 || bestScore <= NEG_INF) {
            return Optional.empty();
        }

        int[] positions = backtrack(back, m, bestCol);
        return Optional.of(new MatchResult(bestScore, positions));
    }

    private static int[] prepareQuery(String query, boolean caseSensitive) {
        int[] pattern = query.codePoints().toArray();
        if (!caseSensitive) {
            for (int i = 0; i < pattern.length; i++) {
                pattern[i] = Character.toLowerCase(pattern[i]);
            }
        }
        return pattern;
    }

    private static boolean matches(int textChar, int patternChar, boolean caseSensitive) {
        if (textChar == patternChar) {
            return true;
        }
        return !caseSensitive && Character.toLowerCase(textChar) == patternChar;
    }

    private static boolean isSubsequence(int[] text, int[] pattern, boolean caseSensitive) {
        int p = 0;
        for (int i = 0; i < text.length && p < pattern.length; i++) {
            if (matches(text[i], pattern[p], caseSensitive)) {
                p++;
            }
        }
        return p == pattern.length;
    }

    private static int[] computeBonuses(int[] text) {
        int[] bonus = new int[text.length];
        int prevClass = CHAR_WHITE;
        for (int i = 0; i < text.length; i++) {
            int clazz = charClass(text[i]);
            bonus[i] = bonusFor(prevClass, clazz);
            prevClass = clazz;
        }
        return bonus;
    }

    private static int[] backtrack(int[][] back, int m, int lastCol) {
        int[] positions = new int[m];
        int col = lastCol;
        for (int i = m - 1; i >= 0; i--) {
            positions[i] = col;
            col = back[i][col];
        }
        return positions;
    }
}
