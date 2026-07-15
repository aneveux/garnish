/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.picker;

import static dev.tamboui.toolkit.Toolkit.column;
import static org.assertj.core.api.Assertions.assertThat;

import dev.tamboui.buffer.Buffer;
import dev.tamboui.css.engine.StyleEngine;
import dev.tamboui.layout.Rect;
import dev.tamboui.style.Color;
import dev.tamboui.style.Style;
import dev.tamboui.terminal.Frame;
import dev.tamboui.toolkit.element.DefaultRenderContext;
import dev.tamboui.toolkit.element.RenderContext;
import dev.tamboui.toolkit.elements.Column;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.RenderThreadTestAccess;
import dev.tamboui.tui.bindings.BindingSets;
import dev.tamboui.tui.bindings.Bindings;
import dev.tamboui.tui.event.KeyCode;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.tui.event.KeyModifiers;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import me.neveux.garnish.fuzzy.CaseMode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("FuzzyPicker")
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

  private FuzzyPicker<String> picker(List<String> items, PickerConfig<String> config) {
    return Garnish.fuzzyPicker(items, java.util.function.Function.identity(), config);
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

  @Nested
  @DisplayName("filtering — query narrows the results list")
  class Filtering {

    @Test
    @DisplayName("shows all items when the query is empty")
    void showsAllItems_whenQueryEmpty() {
      assertThat(picker(FRUITS).matchCount()).isEqualTo(FRUITS.size());
    }

    @Test
    @DisplayName("narrows the list as the query is typed")
    void narrowsList_asQueryTyped() {
      FuzzyPicker<String> picker = picker(FRUITS);
      type(picker, "ap");
      assertThat(picker.matchCount()).isEqualTo(3); // apple, apricot, grape
      assertThat(picker.query()).isEqualTo("ap");
    }

    @Test
    @DisplayName("shows nothing when no items match the query")
    void showsNothing_whenNoMatch() {
      FuzzyPicker<String> picker = picker(FRUITS);
      type(picker, "xyz");
      assertThat(picker.matchCount()).isZero();
      assertThat(picker.selection()).isEmpty();
    }

    @Test
    @DisplayName("backspace widens the results by shortening the query")
    void backspace_widensResults() {
      FuzzyPicker<String> picker = picker(FRUITS);
      type(picker, "ban");
      assertThat(picker.matchCount()).isEqualTo(1);
      press(picker, KeyCode.BACKSPACE);
      press(picker, KeyCode.BACKSPACE);
      assertThat(picker.query()).isEqualTo("b");
      assertThat(picker.matchCount()).isEqualTo(2); // banana, blueberry
    }
  }

  // ── selection / navigation ──────────────────────────────────────────────

  @Nested
  @DisplayName("selection — keyboard navigation moves the cursor")
  class Selection {

    @Test
    @DisplayName("first match is selected by default")
    void selectsFirstMatch_byDefault() {
      FuzzyPicker<String> picker = picker(FRUITS);
      type(picker, "ap");
      assertThat(picker.selection()).contains("apple");
    }

    @Test
    @DisplayName("arrow-down moves the selection to the next item")
    void arrowDown_movesSelection() {
      FuzzyPicker<String> picker = picker(FRUITS);
      press(picker, KeyCode.DOWN);
      assertThat(picker.selection()).contains("apricot");
    }

    @Test
    @DisplayName("arrow-up from the top stays at the top item")
    void arrowUp_fromTop_staysAtTop() {
      FuzzyPicker<String> picker = picker(FRUITS);
      press(picker, KeyCode.UP);
      assertThat(picker.selection()).contains("apple");
    }

    @Test
    @DisplayName("ENTER resolves the selected item via the onSelect callback")
    void enter_resolvesSelectedItem() {
      AtomicReference<String> chosen = new AtomicReference<>();
      FuzzyPicker<String> picker =
          picker(FRUITS, PickerConfig.<String>defaults().onSelect(chosen::set));
      type(picker, "cher");
      press(picker, KeyCode.ENTER);
      assertThat(chosen.get()).isEqualTo("cherry");
    }

    @Test
    @DisplayName("ESCAPE invokes the cancel callback")
    void escape_invokesCancel() {
      AtomicBoolean cancelled = new AtomicBoolean(false);
      FuzzyPicker<String> picker =
          picker(FRUITS, PickerConfig.<String>defaults().onCancel(() -> cancelled.set(true)));
      press(picker, KeyCode.ESCAPE);
      assertThat(cancelled).isTrue();
    }

    @Test
    @DisplayName("ENTER with no match does not invoke the select callback")
    void enter_withNoMatch_doesNotInvokeSelect() {
      AtomicBoolean selected = new AtomicBoolean(false);
      FuzzyPicker<String> picker =
          picker(FRUITS, PickerConfig.<String>defaults().onSelect(s -> selected.set(true)));
      type(picker, "zzz");
      press(picker, KeyCode.ENTER);
      assertThat(selected).isFalse();
    }

    @Test
    @DisplayName("key events are ignored when the picker is not focused")
    void unfocused_ignoresKeys() {
      FuzzyPicker<String> picker = picker(FRUITS);
      EventResult result = picker.handleKeyEvent(KeyEvent.ofChar('a'), false);
      assertThat(result).isEqualTo(EventResult.UNHANDLED);
      assertThat(picker.query()).isEmpty();
    }
  }

  // ── ordering / config ────────────────────────────────────────────────────

  @Nested
  @DisplayName("ordering — sort mode and config flags")
  class Ordering {

    @Test
    @DisplayName("sort(false) preserves input order when filtering")
    void sortFalse_preservesInputOrder() {
      List<String> items = List.of("zzz-a", "aaa-a", "mmm-a");
      FuzzyPicker<String> picker = picker(items, PickerConfig.<String>defaults().sort(false));
      type(picker, "a");
      assertThat(matchingItems(picker)).containsExactly("zzz-a", "aaa-a", "mmm-a");
    }

    @Test
    @DisplayName("sort(true) orders results by match score")
    void sortTrue_ordersByScore() {
      List<String> items = List.of("xx-config-xx", "config");
      FuzzyPicker<String> picker = Garnish.fuzzyPicker(items); // sort defaults to true
      type(picker, "config");
      assertThat(matchingItems(picker)).first().isEqualTo("config");
    }

    @Test
    @DisplayName("SENSITIVE case mode respects query case when filtering")
    void caseSensitive_respectsQueryCase() {
      List<String> items = List.of("Build", "rebuild");
      FuzzyPicker<String> picker =
          picker(items, PickerConfig.<String>defaults().caseMode(CaseMode.SENSITIVE));
      type(picker, "B");
      assertThat(picker.matchCount()).isEqualTo(1);
      assertThat(picker.selection()).contains("Build");
    }
  }

  // ── highlighting ──────────────────────────────────────────────────────

  @Nested
  @DisplayName("highlighting — matched characters are styled")
  class Highlighting {

    @Test
    @DisplayName("matched characters carry the configured match style")
    void matchedChars_carryMatchStyle() {
      // Two matches so we can inspect a non-selected row: the selected row's
      // highlight color intentionally overpaints per-character match styling.
      FuzzyPicker<String> picker =
          picker(
              List.of("apple", "grape"),
              PickerConfig.<String>defaults().matchStyle(Style.EMPTY.fg(Color.RED).bold()));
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
    @DisplayName("picker renders without error when prompt and placeholder are set")
    void rendersWithoutError() {
      FuzzyPicker<String> picker =
          picker(FRUITS, PickerConfig.<String>defaults().prompt("» ").placeholder("Filter…"));
      render(picker);
      assertThat(picker.matchCount()).isEqualTo(FRUITS.size());
    }
  }

  // ── multi-select ──────────────────────────────────────────────────────

  @Nested
  @DisplayName("multi-select — TAB toggles items into the selection set")
  class MultiSelect {

    @Test
    @DisplayName("TAB toggles the highlighted item into the selection set")
    void tab_togglesHighlightedItem() {
      FuzzyPicker<String> picker =
          picker(FRUITS, PickerConfig.<String>defaults().multiSelect(true));
      picker.matchCount(); // force refilter so a row is highlighted
      press(picker, KeyCode.TAB);
      assertThat(picker.toggledItems()).containsExactly("apple");
    }

    @Test
    @DisplayName("TAB advances the selection after each toggle")
    void tab_advancesSelectionAfterToggle() {
      FuzzyPicker<String> picker =
          picker(FRUITS, PickerConfig.<String>defaults().multiSelect(true));
      press(picker, KeyCode.TAB); // toggles apple, moves to apricot
      press(picker, KeyCode.TAB); // toggles apricot
      assertThat(picker.toggledItems()).containsExactly("apple", "apricot");
    }

    @Test
    @DisplayName("TAB twice on the same item untoggles it")
    void tab_twiceOnSameItem_untoggles() {
      FuzzyPicker<String> picker =
          picker(FRUITS, PickerConfig.<String>defaults().multiSelect(true));
      press(picker, KeyCode.TAB); // toggle apple on, advance
      press(picker, KeyCode.UP); // back to apple
      press(picker, KeyCode.TAB); // toggle apple off
      assertThat(picker.toggledItems()).isEmpty();
    }

    @Test
    @DisplayName("ENTER in multi-select mode returns the toggled set")
    void enter_inMultiSelect_returnsToggledSet() {
      AtomicReference<List<String>> chosen = new AtomicReference<>();
      FuzzyPicker<String> picker =
          picker(
              FRUITS, PickerConfig.<String>defaults().multiSelect(true).onSelectMany(chosen::set));
      press(picker, KeyCode.TAB); // apple
      press(picker, KeyCode.TAB); // apricot
      press(picker, KeyCode.ENTER);
      assertThat(chosen.get()).containsExactly("apple", "apricot");
    }

    @Test
    @DisplayName("ENTER in multi-select with nothing toggled falls back to the highlighted item")
    void enter_inMultiSelect_withNothingToggled_fallsBackToHighlighted() {
      AtomicReference<List<String>> chosen = new AtomicReference<>();
      FuzzyPicker<String> picker =
          picker(
              FRUITS, PickerConfig.<String>defaults().multiSelect(true).onSelectMany(chosen::set));
      type(picker, "cher");
      press(picker, KeyCode.ENTER);
      assertThat(chosen.get()).containsExactly("cherry");
    }

    @Test
    @DisplayName("TAB is ignored in single-select mode")
    void tab_isIgnored_whenNotMultiSelect() {
      FuzzyPicker<String> picker = picker(FRUITS); // single-select
      press(picker, KeyCode.TAB);
      assertThat(picker.toggledItems()).isEmpty();
    }

    @Test
    @DisplayName("ESCAPE in multi-select clears the selection when items are toggled")
    void escape_inMultiSelect_withToggledItems_clearsSelection() {
      FuzzyPicker<String> picker =
          picker(FRUITS, PickerConfig.<String>defaults().multiSelect(true));
      press(picker, KeyCode.TAB); // toggle apple
      press(picker, KeyCode.TAB); // toggle apricot
      press(picker, KeyCode.ESCAPE);
      assertThat(picker.toggledItems()).isEmpty();
    }

    @Test
    @DisplayName("ESCAPE in multi-select does not cancel when items are toggled")
    void escape_inMultiSelect_withToggledItems_doesNotCancel() {
      AtomicBoolean cancelled = new AtomicBoolean(false);
      FuzzyPicker<String> picker =
          picker(
              FRUITS,
              PickerConfig.<String>defaults()
                  .multiSelect(true)
                  .onCancel(() -> cancelled.set(true)));
      press(picker, KeyCode.TAB); // toggle apple
      press(picker, KeyCode.ESCAPE);
      assertThat(cancelled).isFalse();
    }

    @Test
    @DisplayName("ESCAPE in multi-select cancels when nothing is toggled")
    void escape_inMultiSelect_withNothingToggled_cancels() {
      AtomicBoolean cancelled = new AtomicBoolean(false);
      FuzzyPicker<String> picker =
          picker(
              FRUITS,
              PickerConfig.<String>defaults()
                  .multiSelect(true)
                  .onCancel(() -> cancelled.set(true)));
      press(picker, KeyCode.ESCAPE);
      assertThat(cancelled).isTrue();
    }

    @Test
    @DisplayName("ESCAPE twice in multi-select cancels after clearing selection first")
    void escape_twice_inMultiSelect_cancels() {
      AtomicBoolean cancelled = new AtomicBoolean(false);
      FuzzyPicker<String> picker =
          picker(
              FRUITS,
              PickerConfig.<String>defaults()
                  .multiSelect(true)
                  .onCancel(() -> cancelled.set(true)));
      press(picker, KeyCode.TAB); // toggle apple
      press(picker, KeyCode.ESCAPE); // clears selection, does not cancel
      press(picker, KeyCode.ESCAPE); // now cancels
      assertThat(cancelled).isTrue();
    }
  }

  // ── CSS theming ─────────────────────────────────────────────────────────

  @Nested
  @DisplayName("CSS theming — custom styles override defaults")
  class CssTheming {

    @Test
    @DisplayName("FuzzyPicker-match CSS selector themes matched characters")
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
              && cell.style()
                  .fg()
                  .map(Object::toString)
                  .orElse("")
                  .toLowerCase()
                  .contains("green")) {
            foundGreenMatch = true;
          }
        }
      }
      assertThat(foundGreenMatch).as("FuzzyPicker-match CSS themes matched characters").isTrue();
    }

    @Test
    @DisplayName("toggled items render with filled toggle markers")
    void multiSelect_rendersToggleMarkers() {
      FuzzyPicker<String> picker =
          picker(FRUITS, PickerConfig.<String>defaults().multiSelect(true));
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
    @DisplayName("custom markers are rendered in place of the defaults")
    void markers_areCustomizable() {
      FuzzyPicker<String> picker =
          picker(FRUITS, PickerConfig.<String>defaults().multiSelect(true).markers("[x] ", "[ ] "));
      press(picker, KeyCode.TAB);
      assertThat(renderToText(picker, 40, 12)).contains("[x]").contains("[ ]");
    }
  }

  // ── custom matcher ────────────────────────────────────────────────────

  @Test
  @DisplayName("custom matcher swaps the ranking backend")
  void matcher_swapsRankingBackend() {
    // A matcher that only matches candidates containing "rr", ignoring the query.
    FuzzyPicker<String> picker =
        picker(
            FRUITS,
            PickerConfig.<String>defaults()
                .matcher(
                    (query, candidate) ->
                        candidate.contains("rr")
                            ? java.util.Optional.of(me.neveux.garnish.fuzzy.MatchResult.of(1))
                            : java.util.Optional.empty()));
    type(picker, "x"); // query is ignored by the custom matcher
    assertThat(matchingItems(picker)).containsExactlyInAnyOrder("blueberry", "cherry");
  }

  @Test
  @DisplayName("null matcher is ignored and the default matcher remains active")
  void matcher_null_isIgnored() {
    FuzzyPicker<String> picker = picker(FRUITS, PickerConfig.<String>defaults().matcher(null));
    type(picker, "ap");
    assertThat(picker.matchCount()).isEqualTo(3); // default matcher still active
  }

  // ── grammar ─────────────────────────────────────────────────────────────

  @Test
  @DisplayName("grammar mode applies the prefix operator")
  void grammar_appliesPrefixOperator() {
    FuzzyPicker<String> picker = picker(FRUITS, PickerConfig.<String>defaults().grammar(true));
    type(picker, "^ap");
    assertThat(matchingItems(picker)).containsExactlyInAnyOrder("apple", "apricot");
  }

  @Test
  @DisplayName("grammar mode applies the negate operator")
  void grammar_appliesNegateOperator() {
    FuzzyPicker<String> picker = picker(FRUITS, PickerConfig.<String>defaults().grammar(true));
    type(picker, "!a"); // exclude anything containing 'a'
    assertThat(matchingItems(picker)).containsExactlyInAnyOrder("cherry", "blueberry");
  }

  @Test
  @DisplayName("grammar(true) enables fzf query syntax")
  void grammar_true_enablesFzfQuerySyntax() {
    FuzzyPicker<String> picker = picker(FRUITS, PickerConfig.<String>defaults().grammar(true));
    type(picker, "^apple");
    assertThat(matchingItems(picker)).containsExactly("apple");
    assertThat(matchingItems(picker)).doesNotContain("apricot");
  }

  // ── pointer ───────────────────────────────────────────────────────────────

  @Nested
  @DisplayName("pointer — cursor indicator tracks selected row")
  class Pointer {

    @Test
    @DisplayName("custom pointer symbol appears before the selected row")
    void pointer_customSymbol_appearsBeforeSelection() {
      FuzzyPicker<String> picker = picker(FRUITS, PickerConfig.<String>defaults().pointer("-> "));
      assertThat(renderToText(picker, 40, 12)).contains("->");
    }
  }

  // ── counter / header / no-match ──────────────────────────────────────────

  @Nested
  @DisplayName("counter — item count badge updates with filtering")
  class Counter {

    @Test
    @DisplayName("showCounter renders matched/total count")
    void showCounter_rendersMatchedOverTotal() {
      FuzzyPicker<String> picker =
          picker(FRUITS, PickerConfig.<String>defaults().showCounter(true));
      type(picker, "ap");
      assertThat(renderToText(picker, 40, 12)).contains("3/6");
    }

    @Test
    @DisplayName("header text is rendered in the picker")
    void header_isRendered() {
      FuzzyPicker<String> picker =
          picker(FRUITS, PickerConfig.<String>defaults().header("Pick a fruit"));
      assertThat(renderToText(picker, 40, 12)).contains("Pick a fruit");
    }

    @Test
    @DisplayName("no-match text is shown when nothing matches the query")
    void noMatchText_shownWhenNothingMatches() {
      FuzzyPicker<String> picker =
          picker(FRUITS, PickerConfig.<String>defaults().noMatchText("nothing here"));
      type(picker, "zzz");
      assertThat(renderToText(picker, 40, 12)).contains("nothing here");
    }
  }

  // ── preview ─────────────────────────────────────────────────────────────

  @Nested
  @DisplayName("preview — right pane renders item text")
  class Preview {

    @Test
    @DisplayName("preview pane renders the highlighted item's content")
    void preview_rendersHighlightedItemContent() {
      FuzzyPicker<String> picker =
          picker(FRUITS, PickerConfig.<String>defaults().preview(fruit -> "PREVIEW:" + fruit));
      type(picker, "cher");
      assertThat(renderToText(picker, 80, 12)).contains("PREVIEW:cherry");
    }

    @Test
    @DisplayName("NONE preview position suppresses the preview pane")
    void preview_none_suppressesPane() {
      FuzzyPicker<String> picker =
          picker(
              FRUITS,
              PickerConfig.<String>defaults()
                  .preview(fruit -> "PREVIEW:" + fruit)
                  .previewPosition(PreviewPosition.NONE));
      assertThat(renderToText(picker, 80, 12)).doesNotContain("PREVIEW");
    }

    @Test
    @DisplayName("BOTTOM preview position renders the preview below the list")
    void previewBottom_rendersPreviewBelowList() {
      FuzzyPicker<String> picker =
          picker(
              FRUITS,
              PickerConfig.<String>defaults()
                  .preview(item -> "PREVIEW:" + item)
                  .previewPosition(PreviewPosition.BOTTOM));
      type(picker, "cher");
      assertThat(renderToText(picker, 80, 20)).contains("PREVIEW:cherry");
    }
  }

  // ── theme ─────────────────────────────────────────────────────────────

  @Nested
  @DisplayName("theme — PickerTheme applies built-in color schemes")
  class Theme {

    @Test
    @DisplayName("theme applies the match style to matched characters only")
    void theme_appliesMatchStyle() {
      FuzzyPicker<String> picker =
          picker(
              List.of("apple", "grape"),
              PickerConfig.<String>defaults()
                  .theme(
                      me.neveux.garnish.theme.PickerTheme.defaults()
                          .withMatch(Style.EMPTY.fg(Color.RED).bold())));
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
  }

  // ── initial query / reverse ──────────────────────────────────────────────

  @Nested
  @DisplayName("initialQuery — picker opens with pre-filled query")
  class InitialQuery {

    @Test
    @DisplayName("initial query filters the list immediately on open")
    void initialQuery_filtersImmediately() {
      FuzzyPicker<String> picker = picker(FRUITS, PickerConfig.<String>defaults().query("ban"));
      assertThat(picker.matchCount()).isEqualTo(1);
      assertThat(picker.selection()).contains("banana");
    }

    @Test
    @DisplayName("reverse(true) renders without error")
    void reverse_rendersWithoutError() {
      FuzzyPicker<String> picker = picker(FRUITS, PickerConfig.<String>defaults().reverse(true));
      assertThat(renderToText(picker, 40, 12)).contains("apple");
    }
  }

  // ── UI polish (plan #003) ──────────────────────────────────────────────────

  @Nested
  @DisplayName("UI polish — borders, icons, dimensions")
  class UiPolish {

    @Test
    @DisplayName("TAB toggles an item when the picker is embedded in a Column")
    void tab_togglesItem_whenEmbeddedInColumn() {
      FuzzyPicker<String> picker =
          picker(FRUITS, PickerConfig.<String>defaults().multiSelect(true));
      picker.matchCount(); // force initial refilter so selection is seeded
      Column wrapper = column(picker);
      wrapper.handleKeyEvent(new KeyEvent(KeyCode.TAB, KeyModifiers.NONE, 0), true);
      assertThat(picker.toggledItems())
          .as("TAB dispatched through Column wrapper must toggle the highlighted item")
          .isNotEmpty();
    }

    @Test
    @DisplayName("minimal icon preset removes the default filled-circle marker")
    void icons_minimal_changesPointerAndMarkers() {
      FuzzyPicker<String> picker =
          picker(
              FRUITS,
              PickerConfig.<String>defaults().multiSelect(true).icons(PickerIcons.minimal()));
      press(picker, KeyCode.TAB);
      String rendered = renderToText(picker, 40, 12);
      assertThat(rendered)
          .as("minimal icon preset must not contain the default filled-circle marker")
          .doesNotContain("◉");
    }

    @Test
    @DisplayName("visibleItems(5) produces height 6 (5 list rows + 1 query row)")
    void visibleItems_setsFiveRows_heightIsSix() {
      FuzzyPicker<String> picker = picker(FRUITS, PickerConfig.<String>defaults().visibleItems(5));
      var size = picker.preferredSize(80, 20, RenderContext.empty());
      assertThat(size.height())
          .as("5 visible list rows + 1 query row must produce height 6")
          .isEqualTo(6);
    }

    @Test
    @DisplayName("visibleItems(5) with a header produces height 7")
    void visibleItems_withHeader_heightIsSeven() {
      FuzzyPicker<String> picker =
          picker(FRUITS, PickerConfig.<String>defaults().visibleItems(5).header("Pick:"));
      var size = picker.preferredSize(80, 20, RenderContext.empty());
      assertThat(size.height())
          .as("5 visible list rows + 1 query row + 1 header row must produce height 7")
          .isEqualTo(7);
    }

    @Test
    @DisplayName("inputBorder(true) renders a box-drawing character in the input area")
    void inputBorder_true_producesBorderCharInBuffer() {
      FuzzyPicker<String> picker =
          picker(FRUITS, PickerConfig.<String>defaults().inputBorder(true));
      Buffer buffer = Buffer.empty(Rect.of(40, 10));
      Frame frame = Frame.forTesting(buffer);
      picker.render(frame, frame.area(), RenderContext.empty());

      boolean foundBorder = false;
      outer:
      for (int y = 0; y < 3; y++) {
        for (int x = 0; x < buffer.area().width(); x++) {
          String s = buffer.get(x, y).symbol();
          if ("─".equals(s)
              || "│".equals(s)
              || "┌".equals(s)
              || "┐".equals(s)
              || "└".equals(s)
              || "┘".equals(s)
              || "╭".equals(s)
              || "╮".equals(s)
              || "╰".equals(s)
              || "╯".equals(s)) {
            foundBorder = true;
            break outer;
          }
        }
      }
      assertThat(foundBorder)
          .as("inputBorder(true) must render a box-drawing character in the input area rows")
          .isTrue();
    }

    @Test
    @DisplayName("listBorder(true) renders a box-drawing character in the list area")
    void listBorder_true_producesBorderCharInBuffer() {
      FuzzyPicker<String> picker = picker(FRUITS, PickerConfig.<String>defaults().listBorder(true));
      Buffer buffer = Buffer.empty(Rect.of(40, 12));
      Frame frame = Frame.forTesting(buffer);
      picker.render(frame, frame.area(), RenderContext.empty());

      boolean foundBorder = false;
      outer:
      for (int y = 0; y < buffer.area().height(); y++) {
        for (int x = 0; x < buffer.area().width(); x++) {
          String s = buffer.get(x, y).symbol();
          if ("─".equals(s)
              || "│".equals(s)
              || "┌".equals(s)
              || "┐".equals(s)
              || "└".equals(s)
              || "┘".equals(s)
              || "╭".equals(s)
              || "╮".equals(s)
              || "╰".equals(s)
              || "╯".equals(s)) {
            foundBorder = true;
            break outer;
          }
        }
      }
      assertThat(foundBorder)
          .as("listBorder(true) must render at least one box-drawing character")
          .isTrue();
    }

    @Test
    @DisplayName("previewWidth(40) renders content in the right half of the buffer")
    void previewWidth_fortyPercent_rendersPreviewPane() {
      FuzzyPicker<String> picker =
          picker(
              FRUITS,
              PickerConfig.<String>defaults()
                  .preview(fruit -> "PREVIEW:" + fruit)
                  .previewWidth(40));
      Buffer buffer = Buffer.empty(Rect.of(80, 12));
      Frame frame = Frame.forTesting(buffer);
      picker.render(frame, frame.area(), RenderContext.empty());

      boolean foundContentInRightHalf = false;
      outer:
      for (int y = 0; y < buffer.area().height(); y++) {
        for (int x = 40; x < buffer.area().width(); x++) {
          String s = buffer.get(x, y).symbol();
          if (s != null && !s.isBlank()) {
            foundContentInRightHalf = true;
            break outer;
          }
        }
      }
      assertThat(foundContentInRightHalf)
          .as("previewWidth(40) must cause the right half of the buffer to contain preview content")
          .isTrue();
    }
  }

  // ── plan #004: TAB routing + layout ──────────────────────────────────────

  @Nested
  @DisplayName("TAB routing — key reaches widget when unbound at runner level")
  class TabRouting {

    @Test
    @DisplayName("TAB with unbound focusNext is handled by the picker as a toggle")
    void tab_withUnboundFocusNext_isHandledByPicker() {
      Bindings noFocusNext = BindingSets.defaults().toBuilder().unbind("focusNext").build();
      KeyEvent tab = new KeyEvent(KeyCode.TAB, KeyModifiers.NONE, 0, noFocusNext);

      assertThat(tab.isFocusNext())
          .as("sanity: TAB with focusNext unbound must NOT match isFocusNext()")
          .isFalse();
      assertThat(tab.isKey(KeyCode.TAB))
          .as("sanity: isKey(TAB) checks key code only, independent of bindings")
          .isTrue();

      FuzzyPicker<String> picker =
          picker(FRUITS, PickerConfig.<String>defaults().multiSelect(true));
      picker.matchCount(); // seed the filter so a selection exists

      picker.handleKeyEvent(tab, true);

      assertThat(picker.toggledItems())
          .as("TAB with unbound focusNext must still toggle the highlighted item via isKey(TAB)")
          .isNotEmpty();
    }

    @Test
    @DisplayName("query row is full-width when preview is positioned RIGHT")
    void previewRight_queryRowIsFullWidth() {
      FuzzyPicker<String> picker =
          picker(
              FRUITS,
              PickerConfig.<String>defaults()
                  .preview(item -> "PREVIEW_TEXT")
                  .previewPosition(PreviewPosition.RIGHT));

      Buffer buffer = Buffer.empty(Rect.of(80, 15));
      Frame frame = Frame.forTesting(buffer);
      picker.render(frame, frame.area(), RenderContext.empty());

      // Row 0 is the query row. After fix, it is full-width — no preview border chars there.
      boolean foundBorderInQueryRow = false;
      for (int x = 0; x < buffer.area().width(); x++) {
        String s = buffer.get(x, 0).symbol();
        if ("│".equals(s) || "╭".equals(s) || "╮".equals(s) || "╰".equals(s) || "╯".equals(s)) {
          foundBorderInQueryRow = true;
          break;
        }
      }
      assertThat(foundBorderInQueryRow)
          .as(
              "query row (row 0) must not contain preview-pane border characters when preview=RIGHT; "
                  + "if it does, the query is confined to the left half of the horizontal split")
          .isFalse();
    }

    @Test
    @DisplayName("visibleItems with inputBorder accounts for two border rows in height")
    void visibleItems_withInputBorder_heightAccountsForBorderRows() {
      FuzzyPicker<String> picker =
          picker(FRUITS, PickerConfig.<String>defaults().visibleItems(5).inputBorder(true));
      var size = picker.preferredSize(80, 20, RenderContext.empty());
      assertThat(size.height())
          .as(
              "5 visible list rows + 1 query row + 2 border rows (top + bottom) must produce height 8")
          .isEqualTo(8);
    }

    @Test
    @DisplayName("visibleItems with both input and list borders accounts for four border rows")
    void visibleItems_withBothBorders_heightAccountsForFourBorderRows() {
      FuzzyPicker<String> picker =
          picker(
              FRUITS,
              PickerConfig.<String>defaults().visibleItems(5).inputBorder(true).listBorder(true));
      var size = picker.preferredSize(80, 20, RenderContext.empty());
      assertThat(size.height())
          .as(
              "5 visible list rows + 1 query row + 2 input-border rows + 2 list-border rows"
                  + " must produce height 10")
          .isEqualTo(10);
    }

    @Test
    @DisplayName("visibleItems with header and both borders sums every fixed row")
    void visibleItems_withHeaderAndBothBorders_heightSumsAllFixedRows() {
      FuzzyPicker<String> picker =
          picker(
              FRUITS,
              PickerConfig.<String>defaults()
                  .visibleItems(5)
                  .header("Pick:")
                  .inputBorder(true)
                  .listBorder(true));
      var size = picker.preferredSize(80, 20, RenderContext.empty());
      assertThat(size.height())
          .as(
              "5 visible list rows + 1 query row + 1 header row + 2 input-border rows"
                  + " + 2 list-border rows must produce height 11")
          .isEqualTo(11);
    }
  }
}
