/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package dev.uilab.garnish.fuzzy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Scores a query against candidate strings, fzf-style.
 * <p>
 * Implementations are stateless and thread-safe. The contract:
 * <ul>
 *   <li>An empty query matches every candidate with score {@code 0} and no positions.</li>
 *   <li>A non-empty query matches only when it is a (fuzzy) subsequence of the candidate.</li>
 *   <li>Returned {@link MatchResult#positions()} are ascending candidate indices.</li>
 * </ul>
 */
public interface FuzzyMatcher {

    /** Base score awarded per matched character. */
    int SCORE_PER_CHAR = 16;

    /**
     * Matches a query against a single candidate.
     *
     * @param query     the search query
     * @param candidate the candidate string to score
     * @return a result when the candidate matches, otherwise {@link Optional#empty()}; never null
     */
    Optional<MatchResult> match(String query, String candidate);

    /**
     * Ranks and filters a list of items by how well their text matches the query.
     * <p>
     * Non-matching items are dropped. Results are ordered by descending score, then
     * (matching fzf's default tiebreak) by ascending candidate length, then by input
     * order (stable sort). An empty query preserves input order, since every item
     * scores equally and the length tiebreak would otherwise scramble it.
     *
     * @param query  the search query
     * @param items  the items to rank
     * @param toText extracts the matchable text from each item
     * @param <T>    the item type
     * @return matching items paired with their scores, best first
     */
    default <T> List<Scored<T>> rank(String query, List<T> items, Function<T, String> toText) {
        record Ranked<T>(T item, MatchResult result, int length) {}
        List<Ranked<T>> ranked = new ArrayList<>(items.size());
        for (T item : items) {
            String text = toText.apply(item);
            match(query, text).ifPresent(result -> ranked.add(new Ranked<>(item, result, (int) text.codePoints().count())));
        }
        Comparator<Ranked<T>> order =
                Comparator.comparingInt((Ranked<T> r) -> r.result().score()).reversed();
        if (!query.isEmpty()) {
            order = order.thenComparingInt(Ranked::length);
        }
        ranked.sort(order);
        return ranked.stream().map(r -> new Scored<>(r.item(), r.result())).toList();
    }

    /**
     * An item paired with its match result.
     *
     * @param item   the matched item
     * @param result the match result for the item
     * @param <T>    the item type
     */
    record Scored<T>(T item, MatchResult result) {}
}
