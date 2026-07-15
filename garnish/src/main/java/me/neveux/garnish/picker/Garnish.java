/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.picker;

import java.util.List;
import java.util.function.Function;

/**
 * Static factory entry points for garnish components, mirroring Tamboui's {@code Toolkit} factory
 * style.
 *
 * <pre>{@code
 * import static me.neveux.garnish.picker.Garnish.fuzzyPicker;
 *
 * var config = PickerConfig.&lt;Branch&gt;defaults().placeholder("Filter…");
 * var picker = fuzzyPicker(branches, Branch::name, config);
 * }</pre>
 */
public final class Garnish {

  private Garnish() {}

  /**
   * Creates a fuzzy picker over arbitrary items using default configuration.
   *
   * @param items the candidate items
   * @param toText extracts the matchable text from each item
   * @param <T> the item type
   * @return a new picker
   */
  public static <T> FuzzyPicker<T> fuzzyPicker(List<T> items, Function<T, String> toText) {
    return new FuzzyPicker<>(items, toText, PickerConfig.defaults());
  }

  /**
   * Creates a fuzzy picker over arbitrary items with the given configuration.
   *
   * @param items the candidate items
   * @param toText extracts the matchable text from each item
   * @param config the picker configuration
   * @param <T> the item type
   * @return a new picker
   */
  public static <T> FuzzyPicker<T> fuzzyPicker(
      List<T> items, Function<T, String> toText, PickerConfig<T> config) {
    return new FuzzyPicker<>(items, toText, config != null ? config : PickerConfig.defaults());
  }

  /**
   * Creates a fuzzy picker over string items using default configuration.
   *
   * @param items the candidate strings
   * @return a new picker
   */
  public static FuzzyPicker<String> fuzzyPicker(List<String> items) {
    return new FuzzyPicker<>(items, Function.identity(), PickerConfig.defaults());
  }

  /**
   * Creates a fuzzy picker over string items with the given configuration.
   *
   * @param items the candidate strings
   * @param config the picker configuration
   * @return a new picker
   */
  public static FuzzyPicker<String> fuzzyPicker(List<String> items, PickerConfig<String> config) {
    return new FuzzyPicker<>(
        items, Function.identity(), config != null ? config : PickerConfig.defaults());
  }
}
