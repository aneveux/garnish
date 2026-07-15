/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.theme;

import dev.tamboui.style.Color;
import dev.tamboui.style.Style;

/**
 * A bundle of styles for a {@code FuzzyPicker}, for consumers that prefer a programmatic
 * theme over CSS.
 * <p>
 * Any {@code null} field means "unset": the picker falls back to its CSS child selector
 * (for example {@code FuzzyPicker-match}) and then to its built-in default. A non-null
 * field is treated as an explicit style and wins over CSS. The {@link #defaults()} theme
 * leaves every field null so the picker behaves exactly as if no theme were applied.
 *
 * @param prompt          style of the prompt before the query
 * @param placeholder     style of the placeholder shown when the query is empty
 * @param match           style of matched characters within a row
 * @param selectedRow     color of the highlighted row
 * @param header          style of the header line
 * @param counter         style of the {@code matched/total} counter
 * @param scrollbarThumb  color of the scrollbar thumb
 */
public record PickerTheme(
        Style prompt,
        Style placeholder,
        Style match,
        Color selectedRow,
        Style header,
        Style counter,
        Color scrollbarThumb) {

    /** A theme with every field unset, deferring entirely to CSS and built-in defaults. */
    public static PickerTheme defaults() {
        return new PickerTheme(null, null, null, null, null, null, null);
    }

    /** A high-contrast Dracula-inspired theme. */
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

    /** A Gruvbox-inspired theme. */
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

    /** A no-color theme that relies on bold and reverse video only. */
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

    /** @return a copy of this theme with the match style replaced. */
    public PickerTheme withMatch(Style match) {
        return new PickerTheme(prompt, placeholder, match, selectedRow, header, counter, scrollbarThumb);
    }

    /** @return a copy of this theme with the selected-row color replaced. */
    public PickerTheme withSelectedRow(Color selectedRow) {
        return new PickerTheme(prompt, placeholder, match, selectedRow, header, counter, scrollbarThumb);
    }
}
