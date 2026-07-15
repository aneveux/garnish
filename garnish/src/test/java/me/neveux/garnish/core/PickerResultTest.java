/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("PickerResult")
class PickerResultTest {

  @Nested
  @DisplayName("cancelled result")
  class Cancelled {

    @Test
    @DisplayName("cancelled result has no items and isCancelled returns true")
    void cancelled_hasNoItemsAndIsCancelled() {
      PickerResult<String> result = PickerResult.cancelled("q");
      assertThat(result.isCancelled()).isTrue();
      assertThat(result.hasSelection()).isFalse();
      assertThat(result.items()).isEmpty();
      assertThat(result.query()).isEqualTo("q");
    }

    @Test
    @DisplayName("first() is empty when result is cancelled")
    void first_isEmpty_whenCancelled() {
      assertThat(PickerResult.cancelled("").first()).isEmpty();
    }
  }

  @Nested
  @DisplayName("confirmed result")
  class Confirmed {

    @Test
    @DisplayName("confirmed with empty list is not cancelled")
    void confirmed_distinguishesEmptyFromCancelled() {
      PickerResult<String> empty = PickerResult.confirmed(List.of(), "q");
      assertThat(empty.isCancelled()).isFalse();
      assertThat(empty.hasSelection()).isFalse();
    }

    @Test
    @DisplayName("first() returns the head item when confirmed")
    void first_returnsHead_whenConfirmed() {
      PickerResult<String> result = PickerResult.confirmed(List.of("a", "b"), "");
      assertThat(result.first()).contains("a");
    }
  }

  @Nested
  @DisplayName("safety — immutability and null normalisation")
  class Safety {

    @Test
    @DisplayName("constructor copies items so caller mutation does not leak")
    void constructor_copiesItems_soCallerMutationDoesNotLeak() {
      List<String> source = new ArrayList<>(List.of("a"));
      PickerResult<String> result = PickerResult.confirmed(source, "");
      source.add("b");
      assertThat(result.items()).containsExactly("a");
    }

    @Test
    @DisplayName("items() returns an immutable list")
    void items_areImmutable() {
      PickerResult<String> result = PickerResult.confirmed(List.of("a"), "");
      assertThatThrownBy(() -> result.items().add("b"))
          .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @DisplayName("null query is normalised to empty string")
    void nullQuery_normalizesToEmpty() {
      assertThat(new PickerResult<>(List.of(), null, true).query()).isEmpty();
    }
  }
}
