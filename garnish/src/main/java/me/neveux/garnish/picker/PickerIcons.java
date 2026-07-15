/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.picker;

/**
 * A bundle of icon strings for a {@code FuzzyPicker}.
 *
 * <p>Any {@code null} field means "keep current value": the picker retains whatever pointer or
 * marker string it already has. A non-null field replaces the current value. The {@link
 * #defaults()} factory returns the same visual defaults that are built into FuzzyPicker.
 *
 * @param pointer the symbol prepended to the highlighted row (e.g. {@code "▶ "})
 * @param selectedMarker the symbol prepended to a toggled row in multi-select (e.g. {@code "◉ "})
 * @param unselectedMarker the symbol prepended to an untoggled row in multi-select (e.g. {@code "○
 *     "})
 */
public record PickerIcons(String pointer, String selectedMarker, String unselectedMarker) {

  /**
   * The built-in defaults: Unicode arrow and filled/empty circles.
   *
   * @return the default icon bundle
   */
  public static PickerIcons defaults() {
    return new PickerIcons("▶ ", "◉ ", "○ ");
  }

  /**
   * Minimal ASCII preset — no arrow pointer, asterisk for selected, spaces for unselected. Useful
   * in environments where Unicode rendering is unreliable.
   *
   * @return the ASCII icon bundle
   */
  public static PickerIcons minimal() {
    return new PickerIcons("  ", "* ", "  ");
  }

  /**
   * Nerd Font preset — uses Nerd Font glyphs for a richer appearance. Requires a Nerd Font to be
   * installed and active in the terminal.
   *
   * @return the Nerd Font icon bundle
   */
  public static PickerIcons nerd() {
    return new PickerIcons(" ", " ", " ");
  }
}
