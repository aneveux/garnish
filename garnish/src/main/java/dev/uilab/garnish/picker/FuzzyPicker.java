/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package dev.uilab.garnish.picker;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

import dev.tamboui.layout.Constraint;
import dev.tamboui.layout.Rect;
import dev.tamboui.style.Color;
import dev.tamboui.style.Style;
import dev.tamboui.terminal.Frame;
import dev.tamboui.text.Line;
import dev.tamboui.text.Span;
import dev.tamboui.text.Text;
import dev.tamboui.toolkit.app.InlineToolkitRunner;
import dev.tamboui.toolkit.element.RenderContext;
import dev.tamboui.toolkit.element.Size;
import dev.tamboui.toolkit.element.StyledElement;
import dev.tamboui.toolkit.elements.ListElement;
import dev.tamboui.toolkit.elements.TextInputElement;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.bindings.Actions;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.tui.event.MouseEvent;
import dev.tamboui.widgets.input.TextInputState;

import dev.uilab.garnish.core.PickerResult;
import dev.uilab.garnish.fuzzy.CaseMode;
import dev.uilab.garnish.fuzzy.FuzzyMatcher;
import dev.uilab.garnish.fuzzy.FzfV2Matcher;
import dev.uilab.garnish.fuzzy.MatchResult;

import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.handleTextInputKey;
import static dev.tamboui.toolkit.Toolkit.richText;
import static dev.tamboui.toolkit.Toolkit.row;
import static dev.tamboui.toolkit.Toolkit.text;

/**
 * An inline, fzf-style fuzzy selector for Tamboui.
 * <p>
 * Composes a query {@link TextInputElement text input} above a scrollable
 * {@link ListElement result list}. As the user types, candidates are ranked by a
 * {@link FuzzyMatcher} (fzf v2 by default) and matched characters are highlighted.
 * <p>
 * The picker is the single focusable unit: it owns key routing for both the query
 * and the list, so arrow keys navigate results while printable keys edit the query.
 * <p>
 * Instances are mutable and not thread-safe. The blocking {@code run}/{@code runMulti}
 * helpers are single-shot and not reentrant: they must not be invoked concurrently on
 * the same picker, though the same instance may be run again once a prior call returns.
 *
 * <h2>Inline usage</h2>
 * <pre>{@code
 * Optional<Branch> picked = FuzzyPicker.prompt(branches, Branch::name);
 * }</pre>
 *
 * <h2>Embedded usage</h2>
 * <pre>{@code
 * var picker = Garnish.fuzzyPicker(branches, Branch::name)
 *     .placeholder("Filter branches…")
 *     .onSelect(branch -> ...);
 * runner.run(() -> picker);
 * }</pre>
 *
 * <h2>CSS selectors</h2>
 * <ul>
 *   <li>{@code FuzzyPicker} — the container</li>
 *   <li>{@code FuzzyPicker-item:selected} — the highlighted row</li>
 *   <li>{@code FuzzyPicker-match} — matched characters within a row</li>
 * </ul>
 *
 * @param <T> the item type
 */
public final class FuzzyPicker<T> extends StyledElement<FuzzyPicker<T>> {

    private static final Style DEFAULT_MATCH_STYLE = Style.EMPTY.fg(Color.YELLOW).bold();

    private final List<T> source;
    private final Function<T, String> toText;
    private final TextInputState query = new TextInputState();
    private final ListElement<FuzzyMatcher.Scored<T>> list = new ListElement<>();

    private FuzzyMatcher matcher;
    private CaseMode caseMode = CaseMode.SMART;
    private String prompt = "> ";
    private String placeholder = "";
    private int height = 10;
    private Style matchStyle; // null = "unset": fall back to CSS (FuzzyPicker-match) then default
    private boolean sort = true;
    private boolean multiSelect = false;

    private final LinkedHashSet<T> toggled = new LinkedHashSet<>();

    private Consumer<T> onSelect = item -> { };
    private Consumer<List<T>> onSelectMany = items -> { };
    private Runnable onCancel = () -> { };

    // Recomputed only when the query text changes.
    private String lastQuery = null;
    private List<FuzzyMatcher.Scored<T>> filtered = List.of();

    // Match style resolved through CSS each render; rows read it during list rendering.
    private Style effectiveMatchStyle = DEFAULT_MATCH_STYLE;

    FuzzyPicker(List<T> items, Function<T, String> toText) {
        this.source = List.copyOf(items);
        this.toText = toText;
        this.matcher = new FzfV2Matcher(caseMode);
        this.list
                .highlightColor(Color.CYAN)
                .highlightSymbol("▶ ")
                .autoScroll()
                .focusable(false);
    }

    // ── configuration ──────────────────────────────────────────────────────

    /** Sets the prompt shown before the query (default {@code "> "}). */
    public FuzzyPicker<T> prompt(String prompt) {
        this.prompt = prompt != null ? prompt : "";
        return this;
    }

    /** Sets the placeholder shown when the query is empty. */
    public FuzzyPicker<T> placeholder(String placeholder) {
        this.placeholder = placeholder != null ? placeholder : "";
        return this;
    }

    /** Sets the initial inline height in lines; the display may grow beyond it. */
    public FuzzyPicker<T> height(int height) {
        this.height = Math.max(2, height);
        return this;
    }

    /** Sets the color of the selected row. */
    public FuzzyPicker<T> highlightColor(Color color) {
        this.list.highlightColor(color);
        return this;
    }

    /**
     * Sets the style applied to matched characters within a row. Passing {@code null}
     * clears the programmatic style so CSS ({@code FuzzyPicker-match}) can apply.
     */
    public FuzzyPicker<T> matchStyle(Style style) {
        this.matchStyle = style;
        return this;
    }

    /** Sets how character case is compared (default {@link CaseMode#SMART}). */
    public FuzzyPicker<T> caseMode(CaseMode caseMode) {
        this.caseMode = caseMode != null ? caseMode : CaseMode.SMART;
        this.matcher = new FzfV2Matcher(this.caseMode);
        this.lastQuery = null;
        return this;
    }

    /** Replaces the matcher used for ranking. */
    public FuzzyPicker<T> matcher(FuzzyMatcher matcher) {
        if (matcher != null) {
            this.matcher = matcher;
            this.lastQuery = null;
        }
        return this;
    }

    /**
     * Controls result ordering. When {@code true} (default) results are ranked by
     * match score; when {@code false} they keep input order and the query only filters.
     */
    public FuzzyPicker<T> sort(boolean sort) {
        this.sort = sort;
        this.lastQuery = null;
        return this;
    }

    /**
     * Enables multi-select mode. Tab toggles the highlighted item, Enter confirms
     * the toggled set (or the highlighted item if nothing is toggled).
     */
    public FuzzyPicker<T> multiSelect(boolean multiSelect) {
        this.multiSelect = multiSelect;
        return this;
    }

    /** Sets the callback invoked with the chosen item on confirm. */
    public FuzzyPicker<T> onSelect(Consumer<T> onSelect) {
        this.onSelect = onSelect != null ? onSelect : item -> { };
        return this;
    }

    /** Sets the callback invoked with all chosen items on confirm in multi-select mode. */
    public FuzzyPicker<T> onSelectMany(Consumer<List<T>> onSelectMany) {
        this.onSelectMany = onSelectMany != null ? onSelectMany : items -> { };
        return this;
    }

    /** Sets the callback invoked when the user cancels (Esc). */
    public FuzzyPicker<T> onCancel(Runnable onCancel) {
        this.onCancel = onCancel != null ? onCancel : () -> { };
        return this;
    }

    @Override
    public boolean isFocusable() {
        return true;
    }

    // ── selection access ─────────────────────────────────────────────────────

    /** Returns the currently highlighted item, if any results match. */
    public Optional<T> selection() {
        refilterIfNeeded();
        if (filtered.isEmpty()) {
            return Optional.empty();
        }
        int index = Math.min(list.selected(), filtered.size() - 1);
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
        if (sort) {
            return matcher.rank(q, source, toText);
        }
        List<FuzzyMatcher.Scored<T>> result = new ArrayList<>();
        for (T item : source) {
            matcher.match(q, toText.apply(item))
                    .ifPresent(m -> result.add(new FuzzyMatcher.Scored<>(item, m)));
        }
        return result;
    }

    private StyledElement<?> renderRow(FuzzyMatcher.Scored<T> scored) {
        String label = toText.apply(scored.item());
        String marker = multiSelect ? (toggled.contains(scored.item()) ? "◉ " : "○ ") : "";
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

    @Override
    public Size preferredSize(int availableWidth, int availableHeight, RenderContext context) {
        return Size.of(availableWidth, height);
    }

    @Override
    protected void renderContent(Frame frame, Rect area, RenderContext context) {
        // Resolve match style through CSS (FuzzyPicker-match) before rendering rows.
        effectiveMatchStyle = resolveEffectiveStyle(context, "match", matchStyle, DEFAULT_MATCH_STYLE);
        refilterIfNeeded();

        TextInputElement input = new TextInputElement(query)
                .placeholder(placeholder)
                .focusable(false)
                .cursorRequiresFocus(false);

        var ui = column(
                row(text(prompt), input).constraint(Constraint.length(1)),
                list
        );
        context.renderChild(ui, frame, area);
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
        if (multiSelect && event.isFocusNext()) {
            toggleCurrent();
            return EventResult.HANDLED;
        }
        if (event.isConfirm()) {
            confirm();
            return EventResult.HANDLED;
        }
        if (event.isCancel()) {
            onCancel.run();
            return EventResult.HANDLED;
        }

        return forwardToQuery(event);
    }

    private void toggleCurrent() {
        selection().ifPresent(item -> {
            if (!toggled.add(item)) {
                toggled.remove(item);
            }
            list.selectNext(filtered.size()); // fzf advances after a toggle
        });
    }

    private void confirm() {
        if (multiSelect) {
            List<T> chosen = toggled.isEmpty()
                    ? selection().map(List::of).orElse(List.of())
                    : List.copyOf(toggled);
            if (!chosen.isEmpty()) {
                onSelectMany.accept(chosen);
            }
        } else {
            selection().ifPresent(onSelect);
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
        return Math.max(1, height - 2);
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
     * Enables multi-select, runs the picker inline, and blocks until the user
     * confirms a set of items or cancels.
     *
     * @return the chosen items, or empty if cancelled
     * @throws Exception if terminal initialization fails
     */
    public List<T> runMulti() throws Exception {
        this.multiSelect = true;
        return runResult().items();
    }

    /**
     * Runs this picker inline and returns a {@link PickerResult} that distinguishes a
     * cancellation from a confirmed (possibly empty) selection and carries the final
     * query text.
     *
     * @return the picker outcome
     * @throws Exception if terminal initialization fails
     */
    public PickerResult<T> runResult() throws Exception {
        List<T> chosen = new ArrayList<>();
        boolean[] cancelled = {false};
        boolean previousMultiSelect = multiSelect;
        Consumer<T> previousSelect = onSelect;
        Consumer<List<T>> previousSelectMany = onSelectMany;
        Runnable previousCancel = onCancel;
        try (InlineToolkitRunner runner = InlineToolkitRunner.builder(height)
                .clearOnClose(true)
                .build()) {
            onSelect = item -> {
                chosen.add(item);
                previousSelect.accept(item);
                runner.quit();
            };
            onSelectMany = items -> {
                chosen.addAll(items);
                previousSelectMany.accept(items);
                runner.quit();
            };
            onCancel = () -> {
                cancelled[0] = true;
                previousCancel.run();
                runner.quit();
            };
            runner.run(() -> this);
        } finally {
            multiSelect = previousMultiSelect;
            onSelect = previousSelect;
            onSelectMany = previousSelectMany;
            onCancel = previousCancel;
        }
        return cancelled[0]
                ? PickerResult.cancelled(query())
                : PickerResult.confirmed(chosen, query());
    }

    /**
     * Convenience: builds a picker over {@code items} and runs it inline.
     *
     * @param items  the candidate items
     * @param toText extracts matchable text from each item
     * @param <T>    the item type
     * @return the chosen item, or empty if cancelled
     * @throws Exception if terminal initialization fails
     */
    public static <T> Optional<T> prompt(List<T> items, Function<T, String> toText) throws Exception {
        return new FuzzyPicker<>(items, toText).run();
    }

    /**
     * Convenience: builds a multi-select picker over {@code items} and runs it inline.
     *
     * @param items  the candidate items
     * @param toText extracts matchable text from each item
     * @param <T>    the item type
     * @return the chosen items, or empty if cancelled
     * @throws Exception if terminal initialization fails
     */
    public static <T> List<T> promptMulti(List<T> items, Function<T, String> toText) throws Exception {
        return new FuzzyPicker<>(items, toText).runMulti();
    }

    /**
     * Convenience: builds a picker over {@code items}, runs it inline, and returns the
     * full {@link PickerResult} (cancel vs confirm plus the final query).
     *
     * @param items  the candidate items
     * @param toText extracts matchable text from each item
     * @param <T>    the item type
     * @return the picker outcome
     * @throws Exception if terminal initialization fails
     */
    public static <T> PickerResult<T> promptResult(List<T> items, Function<T, String> toText) throws Exception {
        return new FuzzyPicker<>(items, toText).runResult();
    }
}
