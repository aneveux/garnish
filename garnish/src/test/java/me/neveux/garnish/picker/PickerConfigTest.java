/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.picker;

import static org.assertj.core.api.Assertions.assertThat;

import me.neveux.garnish.fuzzy.CaseMode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("PickerConfig")
class PickerConfigTest {

  // ── defaults ──────────────────────────────────────────────────────────────

  @Nested
  @DisplayName("defaults() — factory returns a non-null instance with expected values")
  class Defaults {

    @Test
    @DisplayName("defaults() returns a non-null instance")
    void defaults_returnsNonNull() {
      assertThat(PickerConfig.defaults()).isNotNull();
    }

    @Test
    @DisplayName("defaults() prompt is \"> \"")
    void defaults_prompt_isArrowSpace() {
      assertThat(PickerConfig.defaults().prompt()).isEqualTo("> ");
    }

    @Test
    @DisplayName("defaults() placeholder is empty string")
    void defaults_placeholder_isEmpty() {
      assertThat(PickerConfig.defaults().placeholder()).isEqualTo("");
    }

    @Test
    @DisplayName("defaults() height is 10")
    void defaults_height_isTen() {
      assertThat(PickerConfig.defaults().height()).isEqualTo(10);
    }

    @Test
    @DisplayName("defaults() sort is true")
    void defaults_sort_isTrue() {
      assertThat(PickerConfig.defaults().sort()).isTrue();
    }

    @Test
    @DisplayName("defaults() multiSelect is false")
    void defaults_multiSelect_isFalse() {
      assertThat(PickerConfig.defaults().multiSelect()).isFalse();
    }

    @Test
    @DisplayName("defaults() grammar is false")
    void defaults_grammar_isFalse() {
      assertThat(PickerConfig.defaults().grammar()).isFalse();
    }

    @Test
    @DisplayName("defaults() reverse is false")
    void defaults_reverse_isFalse() {
      assertThat(PickerConfig.defaults().reverse()).isFalse();
    }

    @Test
    @DisplayName("defaults() showCounter is false")
    void defaults_showCounter_isFalse() {
      assertThat(PickerConfig.defaults().showCounter()).isFalse();
    }

    @Test
    @DisplayName("defaults() header is empty string")
    void defaults_header_isEmpty() {
      assertThat(PickerConfig.defaults().header()).isEqualTo("");
    }

    @Test
    @DisplayName("defaults() noMatchText is \"no matches\"")
    void defaults_noMatchText_isNoMatches() {
      assertThat(PickerConfig.defaults().noMatchText()).isEqualTo("no matches");
    }

    @Test
    @DisplayName("defaults() selectedMarker is \"◉ \"")
    void defaults_selectedMarker_isFilledCircle() {
      assertThat(PickerConfig.defaults().selectedMarker()).isEqualTo("◉ ");
    }

    @Test
    @DisplayName("defaults() unselectedMarker is \"○ \"")
    void defaults_unselectedMarker_isEmptyCircle() {
      assertThat(PickerConfig.defaults().unselectedMarker()).isEqualTo("○ ");
    }

    @Test
    @DisplayName("defaults() previewPosition is PreviewPosition.RIGHT")
    void defaults_previewPosition_isRight() {
      assertThat(PickerConfig.defaults().previewPosition()).isEqualTo(PreviewPosition.RIGHT);
    }

    @Test
    @DisplayName("defaults() previewBorder is true")
    void defaults_previewBorder_isTrue() {
      assertThat(PickerConfig.defaults().previewBorder()).isTrue();
    }

    @Test
    @DisplayName("defaults() previewMarkdown is false")
    void defaults_previewMarkdown_isFalse() {
      assertThat(PickerConfig.defaults().previewMarkdown()).isFalse();
    }

    @Test
    @DisplayName("defaults() inputBorder is false")
    void defaults_inputBorder_isFalse() {
      assertThat(PickerConfig.defaults().inputBorder()).isFalse();
    }

    @Test
    @DisplayName("defaults() listBorder is false")
    void defaults_listBorder_isFalse() {
      assertThat(PickerConfig.defaults().listBorder()).isFalse();
    }

    @Test
    @DisplayName("defaults() caseMode is CaseMode.SMART")
    void defaults_caseMode_isSmart() {
      assertThat(PickerConfig.defaults().caseMode()).isEqualTo(CaseMode.SMART);
    }
  }

  // ── fluent setters ────────────────────────────────────────────────────────

  @Nested
  @DisplayName("fluent setters — values are stored and the same instance is returned")
  class FluentSetters {

    @Test
    @DisplayName("prompt(String) sets the prompt value")
    void prompt_setsValue() {
      assertThat(PickerConfig.defaults().prompt("$ ").prompt()).isEqualTo("$ ");
    }

    @Test
    @DisplayName("placeholder(String) sets the placeholder value")
    void placeholder_setsValue() {
      assertThat(PickerConfig.defaults().placeholder("Filter…").placeholder()).isEqualTo("Filter…");
    }

    @Test
    @DisplayName("height(int) sets the height value")
    void height_setsValue() {
      assertThat(PickerConfig.defaults().height(15).height()).isEqualTo(15);
    }

    @Test
    @DisplayName("height(int) is min-clamped to 2")
    void height_isClamped_toMin2() {
      assertThat(PickerConfig.defaults().height(1).height()).isEqualTo(2);
      assertThat(PickerConfig.defaults().height(0).height()).isEqualTo(2);
    }

    @Test
    @DisplayName("sort(boolean) sets the sort flag")
    void sort_setsValue() {
      assertThat(PickerConfig.defaults().sort(false).sort()).isFalse();
    }

    @Test
    @DisplayName("multiSelect(boolean) sets the multiSelect flag")
    void multiSelect_setsValue() {
      assertThat(PickerConfig.defaults().multiSelect(true).multiSelect()).isTrue();
    }

    @Test
    @DisplayName("fluent setters return this for chaining")
    void fluentSetters_returnThis() {
      var config = PickerConfig.defaults();
      assertThat(config.prompt("> ")).isSameAs(config);
      assertThat(config.placeholder("hint")).isSameAs(config);
      assertThat(config.height(8)).isSameAs(config);
      assertThat(config.sort(true)).isSameAs(config);
      assertThat(config.multiSelect(false)).isSameAs(config);
    }
  }

  // ── null guards ───────────────────────────────────────────────────────────

  @Nested
  @DisplayName("null guards — null inputs are normalized to safe defaults")
  class NullGuards {

    @Test
    @DisplayName("prompt(null) normalizes to empty string")
    void prompt_null_normalizesToEmpty() {
      assertThat(PickerConfig.defaults().prompt(null).prompt()).isEqualTo("");
    }

    @Test
    @DisplayName("placeholder(null) normalizes to empty string")
    void placeholder_null_normalizesToEmpty() {
      assertThat(PickerConfig.defaults().placeholder(null).placeholder()).isEqualTo("");
    }

    @Test
    @DisplayName("noMatchText(null) normalizes to empty string")
    void noMatchText_null_normalizesToEmpty() {
      assertThat(PickerConfig.defaults().noMatchText(null).noMatchText()).isEqualTo("");
    }

    @Test
    @DisplayName("header(null) normalizes to empty string")
    void header_null_normalizesToEmpty() {
      assertThat(PickerConfig.defaults().header(null).header()).isEqualTo("");
    }
  }
}
