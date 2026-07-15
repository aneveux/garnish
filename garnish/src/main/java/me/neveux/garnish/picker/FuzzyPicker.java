/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.picker;

import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.handleTextInputKey;
import static dev.tamboui.toolkit.Toolkit.panel;
import static dev.tamboui.toolkit.Toolkit.richText;
import static dev.tamboui.toolkit.Toolkit.row;
import static dev.tamboui.toolkit.Toolkit.text;

import dev.tamboui.layout.Constraint;
import dev.tamboui.layout.Rect;
import dev.tamboui.style.Color;
import dev.tamboui.style.Style;
import dev.tamboui.terminal.Frame;
import dev.tamboui.text.Line;
import dev.tamboui.text.Span;
import dev.tamboui.text.Text;
import dev.tamboui.toolkit.app.InlineToolkitRunner;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.element.RenderContext;
import dev.tamboui.toolkit.element.Size;
import dev.tamboui.toolkit.element.StyledElement;
import dev.tamboui.toolkit.elements.ListElement;
import dev.tamboui.toolkit.elements.Panel;
import dev.tamboui.toolkit.elements.TextInputElement;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.bindings.Actions;
import dev.tamboui.tui.bindings.BindingSets;
import dev.tamboui.tui.bindings.Bindings;
import dev.tamboui.tui.event.KeyCode;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.tui.event.MouseEvent;
import dev.tamboui.widgets.input.TextInputState;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import me.neveux.garnish.core.PickerResult;
import me.neveux.garnish.fuzzy.FuzzyMatcher;
import me.neveux.garnish.fuzzy.MatchResult;
import me.neveux.garnish.fuzzy.grammar.GrammarMatcher;

/**
 * An inline, fzf-style fuzzy selector for Tamboui.
 *
 * <p>Composes a query {@link TextInputElement text input} above a scrollable {@link ListElement
 * result list}. As the user types, candidates are ranked by a {@link FuzzyMatcher} (fzf v2 by
 * default) and matched characters are highlighted.
 *
 * <p>The picker is the single focusable unit: it owns key routing for both the query and the list,
 * so arrow keys navigate results while printable keys edit the query.
 *
 * <p>Instances are mutable and not thread-safe. The blocking {@code run}/{@code runMulti} helpers
 * are single-shot and not reentrant: they must not be invoked concurrently on the same picker,
 * though the same instance may be run again once a prior call returns.
 *
 * <h2>Inline usage</h2>
 *
 * <pre>{@code
 * Optional<Branch> picked = FuzzyPicker.prompt(branches, Branch::name);
 * }</pre>
 *
 * <h2>Embedded usage</h2>
 *
 * <pre>{@code
 * PickerConfig<Branch> config = PickerConfig.<Branch>defaults()
 *     .placeholder("Filter branches…")
 *     .onSelect(branch -> ...);
 * var picker = Garnish.fuzzyPicker(branches, Branch::name, config);
 * runner.run(() -> picker);
 * }</pre>
 *
 * <h2>CSS selectors</h2>
 *
 * <ul>
 *   <li>{@code FuzzyPicker} — the container
 *   <li>{@code FuzzyPicker-item:selected} — the highlighted row
 *   <li>{@code FuzzyPicker-match} — matched characters within a row
 * </ul>
 *
 * @param <T> the item type
 */
public final class FuzzyPicker<T> extends StyledElement<FuzzyPicker<T>> {

  private static final Style DEFAULT_MATCH_STYLE = Style.EMPTY.fg(Color.YELLOW).bold();
  private static final Style DEFAULT_PROMPT_STYLE = Style.EMPTY;
  private static final Style DEFAULT_PLACEHOLDER_STYLE = Style.EMPTY.dim();
  private static final Style DEFAULT_HEADER_STYLE = Style.EMPTY.bold();
  private static final Style DEFAULT_COUNTER_STYLE = Style.EMPTY.dim();

  private final List<T> source;
  private final Function<T, String> toText;
  private final PickerConfig<T> config;
  private final TextInputState query = new TextInputState();
  private final ListElement<FuzzyMatcher.Scored<T>> list = new ListElement<>();

  // Runtime state — not part of config
  private GrammarMatcher grammarMatcher; // lazily wraps matcher when grammar is enabled
  private String lastQuery = null;
  private List<FuzzyMatcher.Scored<T>> filtered = List.of();
  private final LinkedHashSet<T> toggled = new LinkedHashSet<>();

  // Styles resolved through CSS each render; read during child rendering.
  private Style effectiveMatchStyle = DEFAULT_MATCH_STYLE;
  private Style effectivePromptStyle = DEFAULT_PROMPT_STYLE;
  private Style effectivePlaceholderStyle = DEFAULT_PLACEHOLDER_STYLE;
  private Style effectiveHeaderStyle = DEFAULT_HEADER_STYLE;
  private Style effectiveCounterStyle = DEFAULT_COUNTER_STYLE;

  FuzzyPicker(List<T> items, Function<T, String> toText, PickerConfig<T> config) {
    this.source = java.util.Collections.unmodifiableList(new ArrayList<>(items));
    this.toText = toText;
    this.config = config != null ? config : PickerConfig.defaults();
    this.list
        .highlightColor(this.config.highlightColor())
        .highlightSymbol(this.config.pointer())
        .scrollbar(this.config.scrollbar())
        .autoScroll()
        .focusable(false);
    if (this.config.scrollbarThumbColor() != null) {
      this.list.scrollbarThumbColor(this.config.scrollbarThumbColor());
    }
    this.query.setText(this.config.query());
  }

  @Override
  public boolean isFocusable() {
    return true;
  }

  // ── selection access ─────────────────────────────────────────────────────────

  /** Returns the currently highlighted item, if any results match. */
  public Optional<T> selection() {
    refilterIfNeeded();
    if (filtered.isEmpty()) {
      return Optional.empty();
    }
    int index = Math.max(0, Math.min(list.selected(), filtered.size() - 1));
    return Optional.of(filtered.get(index).item());
  }

  /** Returns the items toggled in multi-select mode, in toggle order. */
  public List<T> toggledItems() {
    return List.copyOf(toggled);
  }

  /** Returns the current query text. */
  public String query() {
    return query.text();
  }

  /** Returns the number of items currently matching the query. */
  public int matchCount() {
    refilterIfNeeded();
    return filtered.size();
  }

  // ── filtering ─────────────────────────────────────────────────────────

  private void refilterIfNeeded() {
    String current = query.text();
    if (current.equals(lastQuery)) {
      return;
    }
    lastQuery = current;
    filtered = computeFiltered(current);
    list.data(filtered, this::renderRow).selected(0);
  }

  private List<FuzzyMatcher.Scored<T>> computeFiltered(String q) {
    FuzzyMatcher active = effectiveMatcher();
    if (config.sort()) {
      List<T> nonNull = source.stream().filter(item -> toText.apply(item) != null).toList();
      return active.rank(q, nonNull, toText);
    }
    List<FuzzyMatcher.Scored<T>> result = new ArrayList<>();
    for (T item : source) {
      String text = toText.apply(item);
      if (text == null) {
        continue;
      }
      active.match(q, text).ifPresent(m -> result.add(new FuzzyMatcher.Scored<>(item, m)));
    }
    return result;
  }

  private FuzzyMatcher effectiveMatcher() {
    if (!config.grammar()) {
      return config.matcher();
    }
    if (grammarMatcher == null) {
      grammarMatcher = new GrammarMatcher(config.matcher(), config.caseMode());
    }
    return grammarMatcher;
  }

  private StyledElement<?> renderRow(FuzzyMatcher.Scored<T> scored) {
    String label = toText.apply(scored.item());
    String marker =
        config.multiSelect()
            ? (toggled.contains(scored.item())
                ? config.selectedMarker()
                : config.unselectedMarker())
            : "";
    return richText(highlight(marker, label, scored.result()));
  }

  private Text highlight(String marker, String label, MatchResult result) {
    int[] positions = result.positions();
    if (positions.length == 0) {
      return marker.isEmpty() ? Text.from(label) : Text.from(marker + label);
    }
    // positions are code-point indices, so walk the label by code points.
    int[] codePoints = label.codePoints().toArray();
    List<Span> spans = new ArrayList<>();
    if (!marker.isEmpty()) {
      spans.add(Span.raw(marker));
    }
    int cursor = 0;
    int p = 0;
    while (cursor < codePoints.length) {
      int start = cursor;
      if (p < positions.length && positions[p] == cursor) {
        while (p < positions.length && positions[p] == cursor) {
          cursor++;
          p++;
        }
        spans.add(Span.styled(slice(codePoints, start, cursor), effectiveMatchStyle));
      } else {
        while (cursor < codePoints.length && !(p < positions.length && positions[p] == cursor)) {
          cursor++;
        }
        spans.add(Span.raw(slice(codePoints, start, cursor)));
      }
    }
    return Text.from(Line.from(spans));
  }

  private static String slice(int[] codePoints, int from, int to) {
    return new String(codePoints, from, to - from);
  }

  // ── rendering ─────────────────────────────────────────────────────────

  /** Returns the number of fixed non-list rows (query row + optional header row + border rows). */
  private int fixedRows() {
    return 1
        + (config.header().isEmpty() ? 0 : 1)
        + (config.inputBorder() ? 2 : 0)
        + (config.listBorder() ? 2 : 0);
  }

  @Override
  public Size preferredSize(int availableWidth, int availableHeight, RenderContext context) {
    int h = config.listHeight() != null ? config.listHeight() + fixedRows() : config.height();
    return Size.of(availableWidth, h);
  }

  @Override
  protected void renderContent(Frame frame, Rect area, RenderContext context) {
    // Resolve styles through CSS child selectors (FuzzyPicker-*) before rendering.
    effectiveMatchStyle =
        resolveEffectiveStyle(context, "match", config.matchStyle(), DEFAULT_MATCH_STYLE);
    effectivePromptStyle =
        resolveEffectiveStyle(context, "prompt", config.promptStyle(), DEFAULT_PROMPT_STYLE);
    effectivePlaceholderStyle =
        resolveEffectiveStyle(
            context, "placeholder", config.placeholderStyle(), DEFAULT_PLACEHOLDER_STYLE);
    effectiveHeaderStyle =
        resolveEffectiveStyle(context, "header", config.headerStyle(), DEFAULT_HEADER_STYLE);
    effectiveCounterStyle =
        resolveEffectiveStyle(context, "counter", config.counterStyle(), DEFAULT_COUNTER_STYLE);
    refilterIfNeeded();

    context.renderChild(buildLayout(), frame, area);
  }

  private StyledElement<?> buildLayout() {
    var queryRow = buildQueryRow();
    var results = buildResultsArea();

    if (!previewEnabled()) {
      List<Element> rows = new ArrayList<>();
      if (!config.header().isEmpty()) {
        rows.add(
            text(config.header()).style(effectiveHeaderStyle).constraint(Constraint.length(1)));
      }
      if (config.reverse()) {
        rows.add(results);
        rows.add(queryRow);
      } else {
        rows.add(queryRow);
        rows.add(results);
      }
      return column(rows.toArray(new Element[0]));
    }

    StyledElement<?> pane = previewPane();

    if (config.previewPosition() == PreviewPosition.BOTTOM) {
      List<Element> rows = new ArrayList<>();
      if (!config.header().isEmpty()) {
        rows.add(
            text(config.header()).style(effectiveHeaderStyle).constraint(Constraint.length(1)));
      }
      if (config.reverse()) {
        rows.add(results.constraint(Constraint.fill()));
        rows.add(queryRow);
      } else {
        rows.add(queryRow);
        rows.add(results.constraint(Constraint.fill()));
      }
      rows.add(pane.constraint(config.previewSize()));
      return column(rows.toArray(new Element[0]));
    }

    // RIGHT (default): query row is full-width above the horizontal split
    List<Element> outerRows = new ArrayList<>();
    if (!config.header().isEmpty()) {
      outerRows.add(
          text(config.header()).style(effectiveHeaderStyle).constraint(Constraint.length(1)));
    }
    StyledElement<?> splitRow =
        row(results.constraint(Constraint.fill()), pane.constraint(config.previewSize()))
            .constraint(Constraint.fill());

    if (config.reverse()) {
      outerRows.add(splitRow);
      outerRows.add(queryRow);
    } else {
      outerRows.add(queryRow);
      outerRows.add(splitRow);
    }
    return column(outerRows.toArray(new Element[0]));
  }

  private StyledElement<?> buildQueryRow() {
    var input =
        new TextInputElement(query)
            .placeholder(config.placeholder())
            .placeholderStyle(effectivePlaceholderStyle)
            .focusable(false)
            .cursorRequiresFocus(false);

    StyledElement<?> rawQueryRow =
        config.showCounter()
            ? row(
                    text(config.prompt()).style(effectivePromptStyle),
                    input,
                    text(counterText()).style(effectiveCounterStyle))
                .constraint(Constraint.length(1))
            : row(text(config.prompt()).style(effectivePromptStyle), input)
                .constraint(Constraint.length(1));

    return config.inputBorder() ? wrapInBorder(rawQueryRow) : rawQueryRow;
  }

  private StyledElement<?> buildResultsArea() {
    StyledElement<?> rawResults = resultsArea();
    return config.listBorder() ? wrapInBorder(rawResults) : rawResults;
  }

  private Panel wrapInBorder(StyledElement<?> inner) {
    Panel p = panel(inner).rounded();
    if (config.borderColor() != null) {
      p.borderColor(config.borderColor());
    }
    return p;
  }

  private StyledElement<?> resultsArea() {
    if (filtered.isEmpty() && !query.text().isEmpty() && !config.noMatchText().isEmpty()) {
      return text(config.noMatchText());
    }
    return list;
  }

  private String counterText() {
    return "  " + filtered.size() + "/" + source.size();
  }

  private boolean previewEnabled() {
    return config.preview() != null && config.previewPosition() != PreviewPosition.NONE;
  }

  private StyledElement<?> previewPane() {
    String content = selection().map(config.preview()).orElse("");
    StyledElement<?> body =
        config.previewMarkdown()
            ? dev.tamboui.toolkit.markdown.MarkdownElement.markdown(content)
            : richText(content);
    if (!config.previewBorder()) {
      return body;
    }
    Panel p = config.previewTitle().isEmpty() ? panel(body) : panel(config.previewTitle(), body);
    return p.rounded();
  }

  // ── event handling ────────────────────────────────────────────────────

  @Override
  public EventResult handleKeyEvent(KeyEvent event, boolean focused) {
    if (!focused) {
      return EventResult.UNHANDLED;
    }
    refilterIfNeeded();

    if (event.matches(Actions.MOVE_UP)) {
      list.selectPrevious();
      return EventResult.HANDLED;
    }
    if (event.matches(Actions.MOVE_DOWN)) {
      list.selectNext(filtered.size());
      return EventResult.HANDLED;
    }
    if (event.matches(Actions.PAGE_UP)) {
      for (int i = 0; i < pageStep(); i++) {
        list.selectPrevious();
      }
      return EventResult.HANDLED;
    }
    if (event.matches(Actions.PAGE_DOWN)) {
      for (int i = 0; i < pageStep(); i++) {
        list.selectNext(filtered.size());
      }
      return EventResult.HANDLED;
    }
    if (config.multiSelect() && event.isKey(KeyCode.TAB)) {
      toggleCurrent();
      return EventResult.HANDLED;
    }
    if (event.isConfirm()) {
      confirm();
      return EventResult.HANDLED;
    }
    if (event.isCancel()) {
      if (config.multiSelect() && !toggled.isEmpty()) {
        toggled.clear();
        return EventResult.HANDLED;
      }
      config.onCancel().run();
      return EventResult.HANDLED;
    }

    return forwardToQuery(event);
  }

  private void toggleCurrent() {
    selection()
        .ifPresent(
            item -> {
              if (!toggled.add(item)) {
                toggled.remove(item);
              }
              list.selectNext(filtered.size()); // fzf advances after a toggle
            });
  }

  private void confirm() {
    if (config.multiSelect()) {
      List<T> chosen =
          toggled.isEmpty() ? selection().map(List::of).orElse(List.of()) : List.copyOf(toggled);
      if (!chosen.isEmpty()) {
        config.onSelectMany().accept(chosen);
      }
    } else {
      selection().ifPresent(config.onSelect());
    }
  }

  private EventResult forwardToQuery(KeyEvent event) {
    String before = query.text();
    boolean handled = handleTextInputKey(query, event);
    if (handled && !query.text().equals(before)) {
      refilterIfNeeded();
    }
    return handled ? EventResult.HANDLED : EventResult.UNHANDLED;
  }

  @Override
  public EventResult handleMouseEvent(MouseEvent event) {
    return list.handleMouseEvent(event);
  }

  private int pageStep() {
    return Math.max(1, config.height() - 2);
  }

  // ── blocking helpers ────────────────────────────────────────────────────

  /**
   * Runs this picker inline and blocks until the user selects an item or cancels.
   *
   * @return the chosen item, or empty if cancelled
   * @throws Exception if terminal initialization fails
   */
  public Optional<T> run() throws Exception {
    return runResult().first();
  }

  /**
   * Enables multi-select, runs the picker inline, and blocks until the user confirms a set of items
   * or cancels.
   *
   * @return the chosen items, or empty if cancelled
   * @throws Exception if terminal initialization fails
   */
  public List<T> runMulti() throws Exception {
    return runResult(true).items();
  }

  /**
   * Runs this picker inline and returns a {@link PickerResult} that distinguishes a cancellation
   * from a confirmed (possibly empty) selection and carries the final query text.
   *
   * @return the picker outcome
   * @throws Exception if terminal initialization fails
   */
  public PickerResult<T> runResult() throws Exception {
    return runResult(false);
  }

  private PickerResult<T> runResult(boolean forceMultiSelect) throws Exception {
    List<T> chosen = new ArrayList<>();
    boolean[] cancelled = {false};
    boolean previousMultiSelect = config.multiSelect();
    Consumer<T> previousSelect = config.onSelect();
    Consumer<List<T>> previousSelectMany = config.onSelectMany();
    Runnable previousCancel = config.onCancel();
    if (forceMultiSelect) {
      config.multiSelect(true);
    }
    Bindings runBindings =
        config.multiSelect()
            ? BindingSets.defaults().toBuilder().unbind("focusNext").build()
            : BindingSets.defaults();
    try (InlineToolkitRunner runner =
        InlineToolkitRunner.builder(config.height())
            .clearOnClose(true)
            .bindings(runBindings)
            .build()) {
      config.onSelect(
          item -> {
            chosen.add(item);
            previousSelect.accept(item);
            runner.quit();
          });
      config.onSelectMany(
          items -> {
            chosen.addAll(items);
            previousSelectMany.accept(items);
            runner.quit();
          });
      config.onCancel(
          () -> {
            cancelled[0] = true;
            previousCancel.run();
            runner.quit();
          });
      runner.run(() -> this);
    } finally {
      config.multiSelect(previousMultiSelect);
      config.onSelect(previousSelect);
      config.onSelectMany(previousSelectMany);
      config.onCancel(previousCancel);
    }
    return cancelled[0] ? PickerResult.cancelled(query()) : PickerResult.confirmed(chosen, query());
  }

  /**
   * Convenience: builds a picker over {@code items} and runs it inline.
   *
   * @param items the candidate items
   * @param toText extracts matchable text from each item
   * @param <T> the item type
   * @return the chosen item, or empty if cancelled
   * @throws Exception if terminal initialization fails
   */
  public static <T> Optional<T> prompt(List<T> items, Function<T, String> toText) throws Exception {
    return new FuzzyPicker<>(items, toText, PickerConfig.defaults()).run();
  }

  /**
   * Convenience: builds a multi-select picker over {@code items} and runs it inline.
   *
   * @param items the candidate items
   * @param toText extracts matchable text from each item
   * @param <T> the item type
   * @return the chosen items, or empty if cancelled
   * @throws Exception if terminal initialization fails
   */
  public static <T> List<T> promptMulti(List<T> items, Function<T, String> toText)
      throws Exception {
    return new FuzzyPicker<>(items, toText, PickerConfig.defaults()).runMulti();
  }

  /**
   * Convenience: builds a picker over {@code items}, runs it inline, and returns the full {@link
   * PickerResult} (cancel vs confirm plus the final query).
   *
   * @param items the candidate items
   * @param toText extracts matchable text from each item
   * @param <T> the item type
   * @return the picker outcome
   * @throws Exception if terminal initialization fails
   */
  public static <T> PickerResult<T> promptResult(List<T> items, Function<T, String> toText)
      throws Exception {
    return new FuzzyPicker<>(items, toText, PickerConfig.defaults()).runResult();
  }
}
