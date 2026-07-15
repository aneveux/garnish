/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.picker;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import dev.tamboui.buffer.Buffer;
import dev.tamboui.layout.Rect;
import dev.tamboui.terminal.Frame;
import dev.tamboui.toolkit.element.RenderContext;
import dev.tamboui.tui.RenderThreadTestAccess;
import dev.tamboui.tui.event.KeyCode;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.tui.event.KeyModifiers;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * Edge-case tests for FuzzyPicker targeting two bugs:
 *
 * 1. selection() can return a negative list index when list.selected() is
 *    negative — the fix is Math.max(0, list.selected()).
 *
 * 2. computeFiltered passes null results from toText.apply() directly into
 *    the matcher as the candidate string — the fix is to skip null results.
 */
@DisplayName("Wave 1 — Bug Fixes")
class FuzzyPickerEdgeCaseTest {

    @BeforeEach
    void markRenderThread() {
        RenderThreadTestAccess.mark();
    }

    @AfterEach
    void clearRenderThread() {
        RenderThreadTestAccess.clear();
    }

    private void press(FuzzyPicker<?> picker, KeyCode code) {
        picker.handleKeyEvent(new KeyEvent(code, KeyModifiers.NONE, 0), true);
    }

    private void type(FuzzyPicker<String> picker, String text) {
        for (char c : text.toCharArray()) {
            picker.handleKeyEvent(KeyEvent.ofChar(c), true);
        }
    }

    private void render(FuzzyPicker<?> picker) {
        Buffer buffer = Buffer.empty(Rect.of(40, 12));
        Frame frame = Frame.forTesting(buffer);
        picker.render(frame, frame.area(), RenderContext.empty());
    }

    // ── negative selection index ───────────────────────────────────────────────

    @Nested
    @DisplayName("selection() clamps list index to non-negative")
    class SelectionClamp {

        /**
         * FuzzyPicker.selection() currently does:
         *   int index = Math.min(list.selected(), filtered.size() - 1);
         *
         * The fix must be:
         *   int index = Math.max(0, Math.min(list.selected(), filtered.size() - 1));
         *
         * These tests verify the invariant: selection() always returns the first item
         * (not empty) when the list cursor is driven to the minimum possible value via
         * multiple UP keypresses on a non-empty result set.
         *
         * Currently ListElement.selectPrevious() appears to already clamp at 0
         * internally, so these tests happen to pass without the Math.max(0, ...) guard
         * in FuzzyPicker.selection(). However, if that Tamboui behaviour ever changes
         * (or selectPrevious() starts returning -1), FuzzyPicker without the guard
         * would throw IndexOutOfBoundsException while the guarded version would not.
         * These tests document and enforce that invariant.
         *
         * NOTE: Because ListElement already guards against negative indices, these
         * tests currently pass even without the Math.max(0,...) fix in FuzzyPicker.
         * The intent of the production fix is to add a defensive guard in FuzzyPicker
         * itself, independent of Tamboui internals. The null-guard tests in
         * NullToTextResult are the harder-failing Wave 1 cases for FuzzyPicker.
         */
        @Test
        @DisplayName("selection() remains non-empty after repeated UP keypresses at top of list")
        void selection_isNonEmpty_afterRepeatedUpAtTopOfList() {
            FuzzyPicker<String> picker = Garnish.fuzzyPicker(List.of("apple", "banana"));

            // Force an initial filter so lastQuery is set and the list is seeded.
            assertThat(picker.matchCount()).isEqualTo(2);

            // Drive UP past the top — this is the scenario the clamp guard defends against.
            press(picker, KeyCode.UP);
            press(picker, KeyCode.UP);
            press(picker, KeyCode.UP);

            assertThat(picker.selection())
                    .as("selection() must be non-empty after pressing UP at the top of a non-empty list")
                    .isPresent();
        }

        @Test
        @DisplayName("selection() returns the first item, not empty, after excess UP presses")
        void selection_returnsFirstItem_afterExcessUpPresses() {
            FuzzyPicker<String> picker = Garnish.fuzzyPicker(List.of("apple", "banana"));
            assertThat(picker.matchCount()).isEqualTo(2);

            press(picker, KeyCode.UP);

            Optional<String> result = picker.selection();
            assertThat(result)
                    .as("selection() must return the first item when cursor is at/below 0")
                    .contains("apple");
        }
    }

    // ── null toText result ────────────────────────────────────────────────────

    @Nested
    @DisplayName("computeFiltered skips items whose toText result is null")
    class NullToTextResult {

        /**
         * FuzzyPicker.computeFiltered() currently calls:
         *   active.match(q, toText.apply(item))
         * without checking whether toText.apply() returned null.
         *
         * Passing null as the candidate to the matcher causes a NullPointerException
         * inside FzfV2Matcher (or any matcher that calls String methods on candidate).
         *
         * The fix is to skip items where toText.apply() returns null.
         */
        @Test
        @DisplayName("matchCount() skips null-text items without throwing")
        void computeFiltered_skipsNullToTextResult_noException() {
            List<String> items = Arrays.asList("apple", null, "banana");
            FuzzyPicker<String> picker = Garnish.fuzzyPicker(items, item -> item); // null item → null text

            assertThatCode(picker::matchCount)
                    .as("matchCount() must not throw when toText returns null for an item")
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("items with null text are excluded from match results")
        void computeFiltered_excludesNullTextItems_fromResults() {
            List<String> items = Arrays.asList("apple", null, "banana");
            FuzzyPicker<String> picker = Garnish.fuzzyPicker(items, item -> item);

            // With an empty query all non-null items match; the null one must be excluded.
            int count = picker.matchCount();
            assertThat(count)
                    .as("null-text items must be excluded; only apple and banana should match")
                    .isEqualTo(2);
        }

        @Test
        @DisplayName("rendering does not throw when toText returns null for some items")
        void render_doesNotThrow_whenToTextReturnsNullForSomeItems() {
            List<String> items = Arrays.asList("apple", null, "cherry");
            FuzzyPicker<String> picker = Garnish.fuzzyPicker(items, item -> item);

            assertThatCode(() -> render(picker))
                    .as("render must not throw when some items have null text")
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("all-null toText list results in zero matches, no exception")
        void computeFiltered_allNullText_yieldZeroMatchesWithoutException() {
            List<String> items = Arrays.asList(null, null, null);
            FuzzyPicker<String> picker = Garnish.fuzzyPicker(items, item -> item);

            assertThatCode(picker::matchCount).doesNotThrowAnyException();
            assertThat(picker.matchCount()).isZero();
        }
    }
}
