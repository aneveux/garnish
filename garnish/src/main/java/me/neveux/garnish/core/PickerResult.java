/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.core;

import java.util.List;
import java.util.Optional;

/**
 * The outcome of running a picker.
 *
 * <p>Distinguishes a cancellation (the user pressed Esc) from a confirmed selection, even when the
 * confirmed selection is empty. The {@link #query()} captured at the moment the picker closed is
 * also retained.
 *
 * @param items the selected items, in selection order; empty when cancelled
 * @param query the query text when the picker closed
 * @param cancelled whether the user cancelled instead of confirming
 * @param <T> the item type
 */
public record PickerResult<T>(List<T> items, String query, boolean cancelled) {

  /** Copies the item list defensively and normalizes a null query to the empty string. */
  public PickerResult {
    items = List.copyOf(items);
    query = query != null ? query : "";
  }

  /**
   * Creates a confirmed result.
   *
   * @param items the selected items
   * @param query the query text at confirmation
   * @param <T> the item type
   * @return a confirmed (non-cancelled) result
   */
  public static <T> PickerResult<T> confirmed(List<T> items, String query) {
    return new PickerResult<>(items, query, false);
  }

  /**
   * Creates a cancelled result.
   *
   * @param query the query text at cancellation
   * @param <T> the item type
   * @return a cancelled result with no items
   */
  public static <T> PickerResult<T> cancelled(String query) {
    return new PickerResult<>(List.of(), query, true);
  }

  /**
   * @return true if the user cancelled (Esc) rather than confirming.
   */
  public boolean isCancelled() {
    return cancelled;
  }

  /**
   * @return true if the picker confirmed at least one item.
   */
  public boolean hasSelection() {
    return !items.isEmpty();
  }

  /**
   * @return the first selected item, if any.
   */
  public Optional<T> first() {
    return items.isEmpty() ? Optional.empty() : Optional.of(items.get(0));
  }
}
