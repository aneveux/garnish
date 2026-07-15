/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.core;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PickerResultTest {

    @Test
    void cancelled_hasNoItemsAndIsCancelled() {
        PickerResult<String> result = PickerResult.cancelled("q");
        assertThat(result.isCancelled()).isTrue();
        assertThat(result.hasSelection()).isFalse();
        assertThat(result.items()).isEmpty();
        assertThat(result.query()).isEqualTo("q");
    }

    @Test
    void confirmed_distinguishesEmptyFromCancelled() {
        PickerResult<String> empty = PickerResult.confirmed(List.of(), "q");
        assertThat(empty.isCancelled()).isFalse();
        assertThat(empty.hasSelection()).isFalse();
    }

    @Test
    void first_returnsHead_whenConfirmed() {
        PickerResult<String> result = PickerResult.confirmed(List.of("a", "b"), "");
        assertThat(result.first()).contains("a");
    }

    @Test
    void first_isEmpty_whenCancelled() {
        assertThat(PickerResult.cancelled("").first()).isEmpty();
    }

    @Test
    void constructor_copiesItems_soCallerMutationDoesNotLeak() {
        List<String> source = new ArrayList<>(List.of("a"));
        PickerResult<String> result = PickerResult.confirmed(source, "");
        source.add("b");
        assertThat(result.items()).containsExactly("a");
    }

    @Test
    void items_areImmutable() {
        PickerResult<String> result = PickerResult.confirmed(List.of("a"), "");
        assertThatThrownBy(() -> result.items().add("b"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void nullQuery_normalizesToEmpty() {
        assertThat(new PickerResult<>(List.of(), null, true).query()).isEmpty();
    }
}
