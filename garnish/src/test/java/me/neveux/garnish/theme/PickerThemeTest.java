/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.theme;

import static org.assertj.core.api.Assertions.assertThat;

import dev.tamboui.style.Color;
import dev.tamboui.style.Style;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("PickerTheme")
class PickerThemeTest {

  @Test
  @DisplayName("defaults() leaves every field unset")
  void defaults_leaveEveryFieldUnset() {
    PickerTheme theme = PickerTheme.defaults();
    assertThat(theme.prompt()).isNull();
    assertThat(theme.placeholder()).isNull();
    assertThat(theme.match()).isNull();
    assertThat(theme.selectedRow()).isNull();
    assertThat(theme.header()).isNull();
    assertThat(theme.counter()).isNull();
    assertThat(theme.scrollbarThumb()).isNull();
  }

  @Test
  @DisplayName("built-in themes populate match and prompt")
  void builtInThemes_populateMatchAndPrompt() {
    assertThat(PickerTheme.dracula().match()).isNotNull();
    assertThat(PickerTheme.gruvbox().prompt()).isNotNull();
    assertThat(PickerTheme.monochrome().match()).isNotNull();
  }

  @Test
  @DisplayName("monochrome theme uses no colors")
  void monochrome_usesNoColors() {
    assertThat(PickerTheme.monochrome().selectedRow()).isNull();
    assertThat(PickerTheme.monochrome().scrollbarThumb()).isNull();
  }

  @Test
  @DisplayName("withMatch() replaces only the match style")
  void withMatch_replacesOnlyTheMatchStyle() {
    Style red = Style.EMPTY.fg(Color.RED);
    PickerTheme base = PickerTheme.dracula();
    PickerTheme derived = base.withMatch(red);
    assertThat(derived.match()).isEqualTo(red);
    assertThat(derived.prompt()).isEqualTo(base.prompt());
  }

  @Test
  @DisplayName("withSelectedRow() replaces only the selected-row color")
  void withSelectedRow_replacesOnlyTheSelectedRowColor() {
    PickerTheme derived = PickerTheme.gruvbox().withSelectedRow(Color.CYAN);
    assertThat(derived.selectedRow()).isEqualTo(Color.CYAN);
    assertThat(derived.match()).isEqualTo(PickerTheme.gruvbox().match());
  }
}
