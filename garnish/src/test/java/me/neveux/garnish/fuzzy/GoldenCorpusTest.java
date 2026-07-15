/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.fuzzy;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/**
 * Regression test against rankings frozen from real {@code fzf --filter} (v0.73.1).
 *
 * <p>The matcher is a faithful port of fzf's {@code FuzzyMatchV2}, so we assert
 * <em>exact-order</em> parity: garnish must rank the corpus identically to fzf for every query. A
 * divergence is a ranking regression, not an accepted simplification.
 *
 * <p>Regenerate the oracle with:
 *
 * <pre>{@code
 * cd src/test/resources/fuzzy
 * for q in gco config fzf git fbb app java; do
 *   printf '# query: %s\n' "$q"; fzf --filter="$q" < corpus.txt; printf '\n';
 * done > expected.txt
 * }</pre>
 */
@DisplayName("GoldenCorpusTest — fzf v0.73.1 ranking parity")
class GoldenCorpusTest {

  private final FuzzyMatcher matcher = new FzfV2Matcher();
  private final List<String> corpus = readLines("/fuzzy/corpus.txt");
  private final Map<String, List<String>> expected = readExpected("/fuzzy/expected.txt");

  /** Asserts that the matcher ranks every query corpus identically to {@code fzf --filter}. */
  @TestFactory
  Stream<DynamicTest> rankingMatchesFzfExactly() {
    return expected.entrySet().stream()
        .map(
            e ->
                DynamicTest.dynamicTest(
                    "ranking[" + e.getKey() + "]",
                    () -> assertThat(rank(e.getKey())).containsExactlyElementsOf(e.getValue())));
  }

  /** Sanity-checks that every expected line from the oracle actually exists in the corpus. */
  @TestFactory
  Stream<DynamicTest> everyExpectedLineExistsInCorpus() {
    return expected.entrySet().stream()
        .map(
            e ->
                DynamicTest.dynamicTest(
                    "corpusContains[" + e.getKey() + "]",
                    () -> assertThat(corpus).containsAll(e.getValue())));
  }

  /** Verifies that corpus items absent from the oracle do not match their respective query. */
  @TestFactory
  Stream<DynamicTest> corpusItemsNotInExpectedDoNotMatch() {
    return expected.entrySet().stream()
        .map(
            e ->
                DynamicTest.dynamicTest(
                    "rejects[" + e.getKey() + "]",
                    () -> {
                      List<String> matched = rank(e.getKey());
                      assertThat(corpus)
                          .filteredOn(item -> !matched.contains(item))
                          .allSatisfy(
                              item -> assertThat(matcher.match(e.getKey(), item)).isEmpty());
                    }));
  }

  private List<String> rank(String query) {
    return matcher.rank(query, corpus, Function.identity()).stream()
        .map(FuzzyMatcher.Scored::item)
        .toList();
  }

  private static List<String> readLines(String resource) {
    try (BufferedReader reader = open(resource)) {
      List<String> lines = new ArrayList<>();
      String line;
      while ((line = reader.readLine()) != null) {
        if (!line.isBlank()) {
          lines.add(line);
        }
      }
      return lines;
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  /**
   * Parses the oracle file, which uses {@code # query: <q>} header lines to delimit result sets.
   */
  private static Map<String, List<String>> readExpected(String resource) {
    Map<String, List<String>> result = new LinkedHashMap<>();
    try (BufferedReader reader = open(resource)) {
      String line;
      String currentQuery = null;
      while ((line = reader.readLine()) != null) {
        if (line.startsWith("# query: ")) {
          currentQuery = line.substring("# query: ".length());
          result.put(currentQuery, new ArrayList<>());
        } else if (!line.isBlank() && currentQuery != null) {
          result.get(currentQuery).add(line);
        }
      }
      return result;
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static BufferedReader open(String resource) {
    InputStream in = GoldenCorpusTest.class.getResourceAsStream(resource);
    if (in == null) {
      throw new IllegalStateException("Missing test resource: " + resource);
    }
    return new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
  }
}
