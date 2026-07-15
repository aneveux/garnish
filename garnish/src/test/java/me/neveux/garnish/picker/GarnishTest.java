/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.picker;

import static org.assertj.core.api.Assertions.assertThat;

import dev.tamboui.tui.RenderThreadTestAccess;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Garnish factory")
class GarnishTest {

  @BeforeEach
  void markRenderThread() {
    RenderThreadTestAccess.mark();
  }

  @AfterEach
  void clearRenderThread() {
    RenderThreadTestAccess.clear();
  }

  @Test
  @DisplayName("fuzzyPicker(items, toText) returns a non-null picker")
  void fuzzyPicker_withToText_returnsNonNull() {
    FuzzyPicker<String> picker = Garnish.fuzzyPicker(List.of("a"), Function.identity());
    assertThat(picker).isNotNull();
  }

  @Test
  @DisplayName("fuzzyPicker(strings) returns a non-null picker")
  void fuzzyPicker_strings_returnsNonNull() {
    FuzzyPicker<String> picker = Garnish.fuzzyPicker(List.of("a"));
    assertThat(picker).isNotNull();
  }

  // ── PickerConfig overloads (plan #006) ────────────────────────────────────

  @Nested
  @DisplayName("fuzzyPicker(items, toText, config) — new overload accepting PickerConfig")
  class WithConfig {

    @Test
    @DisplayName("fuzzyPicker(items, toText, config) returns a non-null picker")
    void fuzzyPicker_withConfig_returnsNonNull() {
      FuzzyPicker<String> picker =
          Garnish.fuzzyPicker(List.of("a", "b"), Function.identity(), PickerConfig.defaults());
      assertThat(picker).isNotNull();
    }

    @Test
    @DisplayName("fuzzyPicker(strings, config) returns a non-null picker")
    void fuzzyPicker_stringsWithConfig_returnsNonNull() {
      FuzzyPicker<String> picker = Garnish.fuzzyPicker(List.of("x"), PickerConfig.defaults());
      assertThat(picker).isNotNull();
    }

    @Test
    @DisplayName("fuzzyPicker(items, toText, config) picker is backed by all provided items")
    void fuzzyPicker_withConfig_backedByProvidedItems() {
      var items = List.of("alpha", "beta", "gamma");
      FuzzyPicker<String> picker =
          Garnish.fuzzyPicker(items, Function.identity(), PickerConfig.defaults());
      assertThat(picker.matchCount())
          .as("matchCount() with empty query must equal the number of items provided")
          .isEqualTo(items.size());
    }
  }
}
