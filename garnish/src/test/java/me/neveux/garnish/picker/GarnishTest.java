/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.picker;

import java.util.List;
import java.util.function.Function;

import dev.tamboui.tui.RenderThreadTestAccess;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Garnish factory")
class GarnishTest {

    @BeforeEach
    void markRenderThread() {
        RenderThreadTestAccess.mark();
    }

    @AfterEach
    void clearRenderThread() {
        RenderThreadTestAccess.clear();
    }

    @Test
    @DisplayName("fuzzyPicker(items, toText) returns a non-null picker")
    void fuzzyPicker_withToText_returnsNonNull() {
        FuzzyPicker<String> picker = Garnish.fuzzyPicker(List.of("a"), Function.identity());
        assertThat(picker).isNotNull();
    }

    @Test
    @DisplayName("fuzzyPicker(strings) returns a non-null picker")
    void fuzzyPicker_strings_returnsNonNull() {
        FuzzyPicker<String> picker = Garnish.fuzzyPicker(List.of("a"));
        assertThat(picker).isNotNull();
    }
}
