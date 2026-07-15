/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package dev.uilab.garnish.picker;

import java.util.List;
import java.util.function.Function;

/**
 * Static factory entry points for garnish components, mirroring Tamboui's
 * {@code Toolkit} factory style.
 *
 * <pre>{@code
 * import static dev.uilab.garnish.picker.Garnish.fuzzyPicker;
 *
 * var picker = fuzzyPicker(branches, Branch::name).placeholder("Filter…");
 * }</pre>
 */
public final class Garnish {

    private Garnish() {
    }

    /**
     * Creates a fuzzy picker over arbitrary items.
     *
     * @param items  the candidate items
     * @param toText extracts the matchable text from each item
     * @param <T>    the item type
     * @return a new picker
     */
    public static <T> FuzzyPicker<T> fuzzyPicker(List<T> items, Function<T, String> toText) {
        return new FuzzyPicker<>(items, toText);
    }

    /**
     * Creates a fuzzy picker over string items.
     *
     * @param items the candidate strings
     * @return a new picker
     */
    public static FuzzyPicker<String> fuzzyPicker(List<String> items) {
        return new FuzzyPicker<>(items, Function.identity());
    }
}
