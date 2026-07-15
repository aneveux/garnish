/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.theme;

import dev.tamboui.style.Color;
import dev.tamboui.style.Style;

/**
 * A bundle of styles for a {@code FuzzyPicker}, for consumers that prefer a programmatic theme over
 * CSS.
 *
 * <p>Any {@code null} field means "unset": the picker falls back to its CSS child selector (for
 * example {@code FuzzyPicker-match}) and then to its built-in default. A non-null field is treated
 * as an explicit style and wins over CSS. The {@link #defaults()} theme leaves every field null so
 * the picker behaves exactly as if no theme were applied.
 *
 * @param prompt style of the prompt before the query
 * @param placeholder style of the placeholder shown when the query is empty
 * @param match style of matched characters within a row
 * @param selectedRow color of the highlighted row
 * @param header style of the header line
 * @param counter style of the {@code matched/total} counter
 * @param scrollbarThumb color of the scrollbar thumb
 */
public record PickerTheme(
    Style prompt,
    Style placeholder,
    Style match,
    Color selectedRow,
    Style header,
    Style counter,
    Color scrollbarThumb) {

  /** {@return a theme with every field unset, deferring entirely to CSS and built-in defaults} */
  public static PickerTheme defaults() {
    return new PickerTheme(null, null, null, null, null, null, null);
  }

  /** {@return a high-contrast Dracula-inspired theme} */
  public static PickerTheme dracula() {
    return new PickerTheme(
        Style.EMPTY.fg(Color.hex("#bd93f9")).bold(),
        Style.EMPTY.fg(Color.hex("#6272a4")),
        Style.EMPTY.fg(Color.hex("#ff79c6")).bold(),
        Color.hex("#bd93f9"),
        Style.EMPTY.fg(Color.hex("#8be9fd")).bold(),
        Style.EMPTY.fg(Color.hex("#6272a4")),
        Color.hex("#bd93f9"));
  }

  /** {@return a Gruvbox-inspired theme} */
  public static PickerTheme gruvbox() {
    return new PickerTheme(
        Style.EMPTY.fg(Color.hex("#fabd2f")).bold(),
        Style.EMPTY.fg(Color.hex("#928374")),
        Style.EMPTY.fg(Color.hex("#fe8019")).bold(),
        Color.hex("#b8bb26"),
        Style.EMPTY.fg(Color.hex("#83a598")).bold(),
        Style.EMPTY.fg(Color.hex("#928374")),
        Color.hex("#b8bb26"));
  }

  /** {@return a Catppuccin Latte (light) theme} */
  public static PickerTheme catppuccinLatte() {
    return new PickerTheme(
        Style.EMPTY.fg(Color.hex("#7287fd")).bold(),
        Style.EMPTY.fg(Color.hex("#9ca0b0")),
        Style.EMPTY.fg(Color.hex("#ea76cb")).bold(),
        Color.hex("#ccd0da"),
        Style.EMPTY.fg(Color.hex("#04a5e5")).bold(),
        Style.EMPTY.fg(Color.hex("#9ca0b0")),
        Color.hex("#7287fd"));
  }

  /** {@return a Catppuccin Frappé theme} */
  public static PickerTheme catppuccinFrappe() {
    return new PickerTheme(
        Style.EMPTY.fg(Color.hex("#ca9ee6")).bold(),
        Style.EMPTY.fg(Color.hex("#838ba7")),
        Style.EMPTY.fg(Color.hex("#f4b8e4")).bold(),
        Color.hex("#414559"),
        Style.EMPTY.fg(Color.hex("#99d1db")).bold(),
        Style.EMPTY.fg(Color.hex("#838ba7")),
        Color.hex("#ca9ee6"));
  }

  /** {@return a Catppuccin Macchiato theme} */
  public static PickerTheme catppuccinMacchiato() {
    return new PickerTheme(
        Style.EMPTY.fg(Color.hex("#c6a0f6")).bold(),
        Style.EMPTY.fg(Color.hex("#8087a2")),
        Style.EMPTY.fg(Color.hex("#f5bde6")).bold(),
        Color.hex("#363a4f"),
        Style.EMPTY.fg(Color.hex("#91d7e3")).bold(),
        Style.EMPTY.fg(Color.hex("#8087a2")),
        Color.hex("#c6a0f6"));
  }

  /** {@return a Catppuccin Mocha theme} */
  public static PickerTheme catppuccinMocha() {
    return new PickerTheme(
        Style.EMPTY.fg(Color.hex("#cba6f7")).bold(),
        Style.EMPTY.fg(Color.hex("#7f849c")),
        Style.EMPTY.fg(Color.hex("#f5c2e7")).bold(),
        Color.hex("#313244"),
        Style.EMPTY.fg(Color.hex("#89dceb")).bold(),
        Style.EMPTY.fg(Color.hex("#7f849c")),
        Color.hex("#cba6f7"));
  }

  /** {@return a no-color theme that relies on bold and reverse video only} */
  public static PickerTheme monochrome() {
    return new PickerTheme(
        Style.EMPTY.bold(),
        Style.EMPTY.dim(),
        Style.EMPTY.bold().underlined(),
        null,
        Style.EMPTY.bold(),
        Style.EMPTY.dim(),
        null);
  }

  /**
   * Returns a copy of this theme with the match style replaced.
   *
   * @param match style applied to matched characters within a result row
   * @return a new {@link PickerTheme} identical to this one except for the match style
   */
  public PickerTheme withMatch(Style match) {
    return new PickerTheme(
        prompt, placeholder, match, selectedRow, header, counter, scrollbarThumb);
  }

  /**
   * Returns a copy of this theme with the selected-row highlight color replaced.
   *
   * @param selectedRow background color of the highlighted row
   * @return a new {@link PickerTheme} identical to this one except for the selected-row color
   */
  public PickerTheme withSelectedRow(Color selectedRow) {
    return new PickerTheme(
        prompt, placeholder, match, selectedRow, header, counter, scrollbarThumb);
  }
}
