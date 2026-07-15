/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package dev.uilab.garnish.picker;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import dev.tamboui.buffer.Buffer;
import dev.tamboui.layout.Rect;
import dev.tamboui.style.Color;
import dev.tamboui.style.Style;
import dev.tamboui.css.engine.StyleEngine;
import dev.tamboui.terminal.Frame;
import dev.tamboui.toolkit.element.DefaultRenderContext;
import dev.tamboui.toolkit.element.RenderContext;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.RenderThreadTestAccess;
import dev.tamboui.tui.event.KeyCode;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.tui.event.KeyModifiers;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import dev.uilab.garnish.fuzzy.CaseMode;

import static org.assertj.core.api.Assertions.assertThat;

class FuzzyPickerTest {

    private static final List<String> FRUITS =
            List.of("apple", "apricot", "banana", "blueberry", "cherry", "grape");

    @BeforeEach
    void markRenderThread() {
        RenderThreadTestAccess.mark();
    }

    @AfterEach
    void clearRenderThread() {
        RenderThreadTestAccess.clear();
    }

    private FuzzyPicker<String> picker(List<String> items) {
        return Garnish.fuzzyPicker(items);
    }

    private void type(FuzzyPicker<String> picker, String text) {
        for (char c : text.toCharArray()) {
            picker.handleKeyEvent(KeyEvent.ofChar(c), true);
        }
    }

    private void press(FuzzyPicker<String> picker, KeyCode code) {
        picker.handleKeyEvent(new KeyEvent(code, KeyModifiers.NONE, 0), true);
    }

    private void render(FuzzyPicker<String> picker) {
        Buffer buffer = Buffer.empty(Rect.of(40, 12));
        Frame frame = Frame.forTesting(buffer);
        picker.render(frame, frame.area(), RenderContext.empty());
    }

    private List<String> matchingItems(FuzzyPicker<String> picker) {
        press(picker, KeyCode.HOME);
        List<String> items = new ArrayList<>();
        for (int i = 0; i < picker.matchCount(); i++) {
            picker.selection().ifPresent(items::add);
            press(picker, KeyCode.DOWN);
        }
        return items;
    }

    private String renderToText(FuzzyPicker<String> picker, int width, int height) {
        Buffer buffer = Buffer.empty(Rect.of(width, height));
        Frame frame = Frame.forTesting(buffer);
        picker.render(frame, frame.area(), RenderContext.empty());
        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < buffer.area().height(); y++) {
            for (int x = 0; x < buffer.area().width(); x++) {
                sb.append(buffer.get(x, y).symbol());
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    // ── filtering ─────────────────────────────────────────────────────────

    @Test
    void showsAllItems_whenQueryEmpty() {
        assertThat(picker(FRUITS).matchCount()).isEqualTo(FRUITS.size());
    }

    @Test
    void narrowsList_asQueryTyped() {
        FuzzyPicker<String> picker = picker(FRUITS);
        type(picker, "ap");
        assertThat(picker.matchCount()).isEqualTo(3); // apple, apricot, grape
        assertThat(picker.query()).isEqualTo("ap");
    }

    @Test
    void showsNothing_whenNoMatch() {
        FuzzyPicker<String> picker = picker(FRUITS);
        type(picker, "xyz");
        assertThat(picker.matchCount()).isZero();
        assertThat(picker.selection()).isEmpty();
    }

    @Test
    void backspace_widensResults() {
        FuzzyPicker<String> picker = picker(FRUITS);
        type(picker, "ban");
        assertThat(picker.matchCount()).isEqualTo(1);
        press(picker, KeyCode.BACKSPACE);
        press(picker, KeyCode.BACKSPACE);
        assertThat(picker.query()).isEqualTo("b");
        assertThat(picker.matchCount()).isEqualTo(2); // banana, blueberry
    }

    // ── selection / navigation ──────────────────────────────────────────────

    @Test
    void selectsFirstMatch_byDefault() {
        FuzzyPicker<String> picker = picker(FRUITS);
        type(picker, "ap");
        assertThat(picker.selection()).contains("apple");
    }

    @Test
    void arrowDown_movesSelection() {
        FuzzyPicker<String> picker = picker(FRUITS);
        press(picker, KeyCode.DOWN);
        assertThat(picker.selection()).contains("apricot");
    }

    @Test
    void arrowUp_fromTop_staysAtTop() {
        FuzzyPicker<String> picker = picker(FRUITS);
        press(picker, KeyCode.UP);
        assertThat(picker.selection()).contains("apple");
    }

    @Test
    void enter_resolvesSelectedItem() {
        AtomicReference<String> chosen = new AtomicReference<>();
        FuzzyPicker<String> picker = picker(FRUITS).onSelect(chosen::set);
        type(picker, "cher");
        press(picker, KeyCode.ENTER);
        assertThat(chosen.get()).isEqualTo("cherry");
    }

    @Test
    void escape_invokesCancel() {
        AtomicBoolean cancelled = new AtomicBoolean(false);
        FuzzyPicker<String> picker = picker(FRUITS).onCancel(() -> cancelled.set(true));
        press(picker, KeyCode.ESCAPE);
        assertThat(cancelled).isTrue();
    }

    @Test
    void enter_withNoMatch_doesNotInvokeSelect() {
        AtomicBoolean selected = new AtomicBoolean(false);
        FuzzyPicker<String> picker = picker(FRUITS).onSelect(s -> selected.set(true));
        type(picker, "zzz");
        press(picker, KeyCode.ENTER);
        assertThat(selected).isFalse();
    }

    @Test
    void unfocused_ignoresKeys() {
        FuzzyPicker<String> picker = picker(FRUITS);
        EventResult result = picker.handleKeyEvent(KeyEvent.ofChar('a'), false);
        assertThat(result).isEqualTo(EventResult.UNHANDLED);
        assertThat(picker.query()).isEmpty();
    }

    // ── ordering / config ────────────────────────────────────────────────────

    @Test
    void sortFalse_preservesInputOrder() {
        List<String> items = List.of("zzz-a", "aaa-a", "mmm-a");
        FuzzyPicker<String> picker = Garnish.fuzzyPicker(items).sort(false);
        type(picker, "a");
        assertThat(matchingItems(picker)).containsExactly("zzz-a", "aaa-a", "mmm-a");
    }

    @Test
    void sortTrue_ordersByScore() {
        List<String> items = List.of("xx-config-xx", "config");
        FuzzyPicker<String> picker = Garnish.fuzzyPicker(items); // sort defaults to true
        type(picker, "config");
        assertThat(matchingItems(picker)).first().isEqualTo("config");
    }

    @Test
    void caseSensitive_respectsQueryCase() {
        List<String> items = List.of("Build", "rebuild");
        FuzzyPicker<String> picker = Garnish.fuzzyPicker(items).caseMode(CaseMode.SENSITIVE);
        type(picker, "B");
        assertThat(picker.matchCount()).isEqualTo(1);
        assertThat(picker.selection()).contains("Build");
    }

    // ── highlighting ──────────────────────────────────────────────────────

    @Test
    void matchedChars_carryMatchStyle() {
        // Two matches so we can inspect a non-selected row: the selected row's
        // highlight color intentionally overpaints per-character match styling.
        FuzzyPicker<String> picker = Garnish.fuzzyPicker(List.of("apple", "grape"))
                .matchStyle(Style.EMPTY.fg(Color.RED).bold());
        type(picker, "p");

        Buffer buffer = Buffer.empty(Rect.of(40, 12));
        Frame frame = Frame.forTesting(buffer);
        picker.render(frame, frame.area(), RenderContext.empty());

        boolean foundMatchStyled = false;
        for (int y = 0; y < buffer.area().height(); y++) {
            for (int x = 0; x < buffer.area().width(); x++) {
                var cell = buffer.get(x, y);
                if ("p".equals(cell.symbol()) && cell.style().fg().orElse(null) == Color.RED) {
                    foundMatchStyled = true;
                }
            }
        }
        assertThat(foundMatchStyled).as("matched characters rendered with match style").isTrue();
    }

    @Test
    void rendersWithoutError() {
        FuzzyPicker<String> picker = picker(FRUITS).prompt("» ").placeholder("Filter…");
        render(picker);
        assertThat(picker.matchCount()).isEqualTo(FRUITS.size());
    }

    // ── multi-select ──────────────────────────────────────────────────────

    @Test
    void tab_togglesHighlightedItem() {
        FuzzyPicker<String> picker = picker(FRUITS).multiSelect(true);
        picker.matchCount(); // force refilter so a row is highlighted
        press(picker, KeyCode.TAB);
        assertThat(picker.toggledItems()).containsExactly("apple");
    }

    @Test
    void tab_advancesSelectionAfterToggle() {
        FuzzyPicker<String> picker = picker(FRUITS).multiSelect(true);
        press(picker, KeyCode.TAB); // toggles apple, moves to apricot
        press(picker, KeyCode.TAB); // toggles apricot
        assertThat(picker.toggledItems()).containsExactly("apple", "apricot");
    }

    @Test
    void tab_twiceOnSameItem_untoggles() {
        FuzzyPicker<String> picker = picker(FRUITS).multiSelect(true);
        press(picker, KeyCode.TAB); // toggle apple on, advance
        press(picker, KeyCode.UP);  // back to apple
        press(picker, KeyCode.TAB); // toggle apple off
        assertThat(picker.toggledItems()).isEmpty();
    }

    @Test
    void enter_inMultiSelect_returnsToggledSet() {
        AtomicReference<List<String>> chosen = new AtomicReference<>();
        FuzzyPicker<String> picker = picker(FRUITS).multiSelect(true).onSelectMany(chosen::set);
        press(picker, KeyCode.TAB); // apple
        press(picker, KeyCode.TAB); // apricot
        press(picker, KeyCode.ENTER);
        assertThat(chosen.get()).containsExactly("apple", "apricot");
    }

    @Test
    void enter_inMultiSelect_withNothingToggled_fallsBackToHighlighted() {
        AtomicReference<List<String>> chosen = new AtomicReference<>();
        FuzzyPicker<String> picker = picker(FRUITS).multiSelect(true).onSelectMany(chosen::set);
        type(picker, "cher");
        press(picker, KeyCode.ENTER);
        assertThat(chosen.get()).containsExactly("cherry");
    }

    @Test
    void tab_isIgnored_whenNotMultiSelect() {
        FuzzyPicker<String> picker = picker(FRUITS); // single-select
        press(picker, KeyCode.TAB);
        assertThat(picker.toggledItems()).isEmpty();
    }

    // ── CSS theming ─────────────────────────────────────────────────────────

    @Test
    void cssMatchSelector_themesMatchedChars() {
        FuzzyPicker<String> picker = Garnish.fuzzyPicker(List.of("apple", "grape"));
        type(picker, "p");

        StyleEngine engine = StyleEngine.create();
        engine.addStylesheet("FuzzyPicker-match { color: green; }");
        DefaultRenderContext context = DefaultRenderContext.createEmpty();
        context.setStyleEngine(engine);

        Buffer buffer = Buffer.empty(Rect.of(40, 12));
        Frame frame = Frame.forTesting(buffer);
        picker.render(frame, frame.area(), context);

        boolean foundGreenMatch = false;
        for (int y = 0; y < buffer.area().height(); y++) {
            for (int x = 0; x < buffer.area().width(); x++) {
                var cell = buffer.get(x, y);
                if ("p".equals(cell.symbol())
                        && cell.style().fg().map(Object::toString).orElse("").toLowerCase().contains("green")) {
                    foundGreenMatch = true;
                }
            }
        }
        assertThat(foundGreenMatch).as("FuzzyPicker-match CSS themes matched characters").isTrue();
    }

    @Test
    void multiSelect_rendersToggleMarkers() {
        FuzzyPicker<String> picker = picker(FRUITS).multiSelect(true);
        press(picker, KeyCode.TAB); // toggle apple on

        Buffer buffer = Buffer.empty(Rect.of(40, 12));
        Frame frame = Frame.forTesting(buffer);
        picker.render(frame, frame.area(), RenderContext.empty());

        boolean foundFilledMarker = false;
        boolean foundEmptyMarker = false;
        for (int y = 0; y < buffer.area().height(); y++) {
            for (int x = 0; x < buffer.area().width(); x++) {
                String s = buffer.get(x, y).symbol();
                if ("◉".equals(s)) {
                    foundFilledMarker = true;
                }
                if ("○".equals(s)) {
                    foundEmptyMarker = true;
                }
            }
        }
        assertThat(foundFilledMarker).as("toggled item shows filled marker").isTrue();
        assertThat(foundEmptyMarker).as("untoggled items show empty marker").isTrue();
    }

    @Test
    void markers_areCustomizable() {
        FuzzyPicker<String> picker = picker(FRUITS).multiSelect(true).markers("[x] ", "[ ] ");
        press(picker, KeyCode.TAB);
        assertThat(renderToText(picker, 40, 12)).contains("[x]").contains("[ ]");
    }

    // ── custom matcher ────────────────────────────────────────────────────

    @Test
    void matcher_swapsRankingBackend() {
        // A matcher that only matches candidates containing "rr", ignoring the query.
        FuzzyPicker<String> picker = picker(FRUITS).matcher((query, candidate) ->
                candidate.contains("rr")
                        ? java.util.Optional.of(dev.uilab.garnish.fuzzy.MatchResult.of(1))
                        : java.util.Optional.empty());
        type(picker, "x"); // query is ignored by the custom matcher
        assertThat(matchingItems(picker)).containsExactlyInAnyOrder("blueberry", "cherry");
    }

    @Test
    void matcher_null_isIgnored() {
        FuzzyPicker<String> picker = picker(FRUITS).matcher(null);
        type(picker, "ap");
        assertThat(picker.matchCount()).isEqualTo(3); // default matcher still active
    }

    // ── grammar ─────────────────────────────────────────────────────────────

    @Test
    void grammar_appliesPrefixOperator() {
        FuzzyPicker<String> picker = picker(FRUITS).grammar(true);
        type(picker, "^ap");
        assertThat(matchingItems(picker)).containsExactlyInAnyOrder("apple", "apricot");
    }

    @Test
    void grammar_appliesNegateOperator() {
        FuzzyPicker<String> picker = picker(FRUITS).grammar(true);
        type(picker, "!a"); // exclude anything containing 'a'
        assertThat(matchingItems(picker)).containsExactlyInAnyOrder("cherry", "blueberry");
    }

    @Test
    void grammar_true_enablesFzfQuerySyntax() {
        FuzzyPicker<String> picker = picker(FRUITS).grammar(true);
        type(picker, "^apple");
        assertThat(matchingItems(picker)).containsExactly("apple");
        assertThat(matchingItems(picker)).doesNotContain("apricot");
    }

    // ── pointer ───────────────────────────────────────────────────────────────

    @Test
    void pointer_customSymbol_appearsBeforeSelection() {
        FuzzyPicker<String> picker = picker(FRUITS).pointer("-> ");
        assertThat(renderToText(picker, 40, 12)).contains("->");
    }

    // ── counter / header / no-match ──────────────────────────────────────────

    @Test
    void showCounter_rendersMatchedOverTotal() {
        FuzzyPicker<String> picker = picker(FRUITS).showCounter(true);
        type(picker, "ap");
        assertThat(renderToText(picker, 40, 12)).contains("3/6");
    }

    @Test
    void header_isRendered() {
        FuzzyPicker<String> picker = picker(FRUITS).header("Pick a fruit");
        assertThat(renderToText(picker, 40, 12)).contains("Pick a fruit");
    }

    @Test
    void noMatchText_shownWhenNothingMatches() {
        FuzzyPicker<String> picker = picker(FRUITS).noMatchText("nothing here");
        type(picker, "zzz");
        assertThat(renderToText(picker, 40, 12)).contains("nothing here");
    }

    // ── preview ─────────────────────────────────────────────────────────────

    @Test
    void preview_rendersHighlightedItemContent() {
        FuzzyPicker<String> picker = picker(FRUITS)
                .preview(fruit -> "PREVIEW:" + fruit);
        type(picker, "cher");
        assertThat(renderToText(picker, 80, 12)).contains("PREVIEW:cherry");
    }

    @Test
    void preview_none_suppressesPane() {
        FuzzyPicker<String> picker = picker(FRUITS)
                .preview(fruit -> "PREVIEW:" + fruit)
                .previewPosition(PreviewPosition.NONE);
        assertThat(renderToText(picker, 80, 12)).doesNotContain("PREVIEW");
    }

    @Test
    void previewBottom_rendersPreviewBelowList() {
        FuzzyPicker<String> picker = picker(FRUITS)
                .preview(item -> "PREVIEW:" + item)
                .previewPosition(PreviewPosition.BOTTOM);
        type(picker, "cher");
        assertThat(renderToText(picker, 80, 20)).contains("PREVIEW:cherry");
    }

    // ── theme ─────────────────────────────────────────────────────────────

    @Test
    void theme_appliesMatchStyle() {
        FuzzyPicker<String> picker = Garnish.fuzzyPicker(List.of("apple", "grape"))
                .theme(dev.uilab.garnish.theme.PickerTheme.defaults()
                        .withMatch(Style.EMPTY.fg(Color.RED).bold()));
        type(picker, "p");

        Buffer buffer = Buffer.empty(Rect.of(40, 12));
        Frame frame = Frame.forTesting(buffer);
        picker.render(frame, frame.area(), RenderContext.empty());

        boolean foundRed = false;
        boolean foundUnstyledLetter = false;
        for (int y = 0; y < buffer.area().height(); y++) {
            for (int x = 0; x < buffer.area().width(); x++) {
                var cell = buffer.get(x, y);
                if ("p".equals(cell.symbol()) && cell.style().fg().orElse(null) == Color.RED) {
                    foundRed = true;
                }
                if ("a".equals(cell.symbol()) && cell.style().fg().orElse(null) == Color.RED) {
                    foundUnstyledLetter = true; // 'a' is not a match for "p"
                }
            }
        }
        assertThat(foundRed).as("matched 'p' carries the theme match style").isTrue();
        assertThat(foundUnstyledLetter).as("non-matched 'a' must not carry match style").isFalse();
    }

    // ── initial query / reverse ──────────────────────────────────────────────

    @Test
    void initialQuery_filtersImmediately() {
        FuzzyPicker<String> picker = picker(FRUITS).query("ban");
        assertThat(picker.matchCount()).isEqualTo(1);
        assertThat(picker.selection()).contains("banana");
    }

    @Test
    void reverse_rendersWithoutError() {
        FuzzyPicker<String> picker = picker(FRUITS).reverse(true);
        assertThat(renderToText(picker, 40, 12)).contains("apple");
    }
}
