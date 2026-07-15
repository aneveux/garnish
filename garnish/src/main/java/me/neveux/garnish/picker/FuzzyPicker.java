/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.picker;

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
import dev.tamboui.widgets.common.ScrollBarPolicy;
import dev.tamboui.widgets.input.TextInputState;

import me.neveux.garnish.core.PickerResult;
import me.neveux.garnish.fuzzy.CaseMode;
import me.neveux.garnish.fuzzy.FuzzyMatcher;
import me.neveux.garnish.fuzzy.FzfV2Matcher;
import me.neveux.garnish.fuzzy.MatchResult;
import me.neveux.garnish.fuzzy.grammar.GrammarMatcher;
import me.neveux.garnish.theme.PickerTheme;

import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.handleTextInputKey;
import static dev.tamboui.toolkit.Toolkit.markupText;
import static dev.tamboui.toolkit.Toolkit.panel;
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
    private static final Style DEFAULT_PROMPT_STYLE = Style.EMPTY;
    private static final Style DEFAULT_PLACEHOLDER_STYLE = Style.EMPTY.dim();
    private static final Style DEFAULT_HEADER_STYLE = Style.EMPTY.bold();
    private static final Style DEFAULT_COUNTER_STYLE = Style.EMPTY.dim();

    private final List<T> source;
    private final Function<T, String> toText;
    private final TextInputState query = new TextInputState();
    private final ListElement<FuzzyMatcher.Scored<T>> list = new ListElement<>();

    private FuzzyMatcher matcher;
    private GrammarMatcher grammarMatcher; // lazily wraps matcher when grammar is enabled
    private CaseMode caseMode = CaseMode.SMART;
    private String prompt = "> ";
    private String placeholder = "";
    private int height = 10;
    private Style matchStyle; // null = "unset": fall back to CSS (FuzzyPicker-match) then default
    private Style promptStyle;
    private Style placeholderStyle;
    private Style headerStyle;
    private Style counterStyle;
    private boolean sort = true;
    private boolean multiSelect = false;
    private boolean grammar = false;
    private boolean reverse = false;
    private boolean showCounter = false;
    private String header = "";
    private String noMatchText = "no matches";
    private String selectedMarker = "◉ ";
    private String unselectedMarker = "○ ";

    private Function<T, String> preview;
    private PreviewPosition previewPosition = PreviewPosition.RIGHT;
    private Constraint previewSize = Constraint.percentage(50);
    private String previewTitle = "";
    private boolean previewBorder = true;

    private Integer listHeight; // set by visibleItems(); null = use height
    private boolean inputBorder = false;
    private boolean listBorder = false;
    private Color borderColor = null;
    private boolean previewMarkdown = false;

    private final LinkedHashSet<T> toggled = new LinkedHashSet<>();

    private Consumer<T> onSelect = item -> { };
    private Consumer<List<T>> onSelectMany = items -> { };
    private Runnable onCancel = () -> { };

    // Recomputed only when the query text changes.
    private String lastQuery = null;
    private List<FuzzyMatcher.Scored<T>> filtered = List.of();

    // Styles resolved through CSS each render; read during child rendering.
    private Style effectiveMatchStyle = DEFAULT_MATCH_STYLE;
    private Style effectivePromptStyle = DEFAULT_PROMPT_STYLE;
    private Style effectivePlaceholderStyle = DEFAULT_PLACEHOLDER_STYLE;
    private Style effectiveHeaderStyle = DEFAULT_HEADER_STYLE;
    private Style effectiveCounterStyle = DEFAULT_COUNTER_STYLE;

    FuzzyPicker(List<T> items, Function<T, String> toText) {
        this.source = java.util.Collections.unmodifiableList(new ArrayList<>(items));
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

    /** Sets the pointer symbol shown before the highlighted row (default {@code "▶ "}). */
    public FuzzyPicker<T> pointer(String pointer) {
        this.list.highlightSymbol(pointer != null ? pointer : "");
        return this;
    }

    /** Sets the multi-select markers for toggled and untoggled rows. */
    public FuzzyPicker<T> markers(String selected, String unselected) {
        this.selectedMarker = selected != null ? selected : "";
        this.unselectedMarker = unselected != null ? unselected : "";
        return this;
    }

    /** Sets a header line shown above the query (empty hides it). */
    public FuzzyPicker<T> header(String header) {
        this.header = header != null ? header : "";
        return this;
    }

    /** Shows a {@code matched/total} counter beside the prompt. */
    public FuzzyPicker<T> showCounter(boolean showCounter) {
        this.showCounter = showCounter;
        return this;
    }

    /** Sets the message shown in place of the list when nothing matches. */
    public FuzzyPicker<T> noMatchText(String noMatchText) {
        this.noMatchText = noMatchText != null ? noMatchText : "";
        return this;
    }

    /** Renders the list above the query instead of below it. */
    public FuzzyPicker<T> reverse(boolean reverse) {
        this.reverse = reverse;
        return this;
    }

    /** Sets the result-list scrollbar policy. */
    public FuzzyPicker<T> scrollbar(ScrollBarPolicy policy) {
        this.list.scrollbar(policy != null ? policy : ScrollBarPolicy.AS_NEEDED);
        return this;
    }

    /** Sets the scrollbar thumb color. */
    public FuzzyPicker<T> scrollbarThumbColor(Color color) {
        this.list.scrollbarThumbColor(color);
        return this;
    }

    /** Seeds the initial query text. */
    public FuzzyPicker<T> query(String text) {
        this.query.setText(text != null ? text : "");
        this.lastQuery = null;
        return this;
    }

    /**
     * Shows a preview of the highlighted item, rendered from the given text provider.
     * Passing {@code null} disables the preview.
     */
    public FuzzyPicker<T> preview(Function<T, String> preview) {
        this.preview = preview;
        return this;
    }

    /** Sets where the preview pane sits (default {@link PreviewPosition#RIGHT}). */
    public FuzzyPicker<T> previewPosition(PreviewPosition position) {
        this.previewPosition = position != null ? position : PreviewPosition.RIGHT;
        return this;
    }

    /** Sets the preview pane's split size (default 50%). */
    public FuzzyPicker<T> previewSize(Constraint size) {
        this.previewSize = size != null ? size : Constraint.percentage(50);
        return this;
    }

    /** Sets the preview pane's border title. */
    public FuzzyPicker<T> previewTitle(String title) {
        this.previewTitle = title != null ? title : "";
        return this;
    }

    /** Controls whether the preview pane is wrapped in a border (default true). */
    public FuzzyPicker<T> previewBorder(boolean previewBorder) {
        this.previewBorder = previewBorder;
        return this;
    }

    /**
     * Applies a {@link PickerIcons} preset. Each non-null field in the record
     * overrides the corresponding icon; null fields are left unchanged.
     */
    public FuzzyPicker<T> icons(PickerIcons icons) {
        if (icons == null) {
            return this;
        }
        if (icons.pointer() != null) {
            this.list.highlightSymbol(icons.pointer());
        }
        if (icons.selectedMarker() != null || icons.unselectedMarker() != null) {
            markers(
                    icons.selectedMarker() != null ? icons.selectedMarker() : selectedMarker,
                    icons.unselectedMarker() != null ? icons.unselectedMarker() : unselectedMarker);
        }
        return this;
    }

    /**
     * Sets the number of visible list rows. When set, {@link #preferredSize} returns
     * {@code visibleItems + fixedRows()} rather than the configured {@link #height}.
     *
     * @param n the number of list rows to show
     */
    public FuzzyPicker<T> visibleItems(int n) {
        this.listHeight = Math.max(1, n);
        return this;
    }

    /** Wraps the query row in a rounded border panel when {@code true}. */
    public FuzzyPicker<T> inputBorder(boolean inputBorder) {
        this.inputBorder = inputBorder;
        return this;
    }

    /** Wraps the results list in a rounded border panel when {@code true}. */
    public FuzzyPicker<T> listBorder(boolean listBorder) {
        this.listBorder = listBorder;
        return this;
    }

    /** Sets the color applied to both the input and list borders. */
    public FuzzyPicker<T> borderColor(Color borderColor) {
        this.borderColor = borderColor;
        return this;
    }

    /**
     * When {@code true}, preview content is passed through {@link MarkdownRenderer}
     * before display, converting common Markdown patterns to Tamboui markup.
     */
    public FuzzyPicker<T> previewMarkdown(boolean previewMarkdown) {
        this.previewMarkdown = previewMarkdown;
        return this;
    }

    /**
     * Convenience: sets the preview pane split to the given percentage.
     * Delegates to {@link #previewSize(Constraint)}.
     *
     * @param percent percentage of total width/height allocated to the preview pane
     */
    public FuzzyPicker<T> previewWidth(int percent) {
        return previewSize(Constraint.percentage(percent));
    }

    /**
     * Sets the style applied to matched characters within a row. Passing {@code null}
     * clears the programmatic style so CSS ({@code FuzzyPicker-match}) can apply.
     */
    public FuzzyPicker<T> matchStyle(Style style) {
        this.matchStyle = style;
        return this;
    }

    /**
     * Applies a {@link PickerTheme}. Each non-null field is set as an explicit style and
     * wins over CSS; null fields are left to CSS and the built-in defaults. Passing
     * {@code null} resets every themed style to unset.
     */
    public FuzzyPicker<T> theme(PickerTheme theme) {
        PickerTheme t = theme != null ? theme : PickerTheme.defaults();
        this.promptStyle = t.prompt();
        this.placeholderStyle = t.placeholder();
        this.matchStyle = t.match();
        this.headerStyle = t.header();
        this.counterStyle = t.counter();
        if (t.selectedRow() != null) {
            this.list.highlightColor(t.selectedRow());
        }
        if (t.scrollbarThumb() != null) {
            this.list.scrollbarThumbColor(t.scrollbarThumb());
        }
        return this;
    }

    /** Sets how character case is compared (default {@link CaseMode#SMART}). */
    public FuzzyPicker<T> caseMode(CaseMode caseMode) {
        this.caseMode = caseMode != null ? caseMode : CaseMode.SMART;
        this.matcher = new FzfV2Matcher(this.caseMode);
        this.grammarMatcher = null;
        this.lastQuery = null;
        return this;
    }

    /** Replaces the matcher used for ranking. */
    public FuzzyPicker<T> matcher(FuzzyMatcher matcher) {
        if (matcher != null) {
            this.matcher = matcher;
            this.grammarMatcher = null;
            this.lastQuery = null;
        }
        return this;
    }

    /**
     * Enables fzf's query grammar: space-separated terms are ANDed, {@code |} ORs them,
     * {@code 'exact}, {@code ^prefix}, {@code suffix$}, and {@code !negate} select the
     * match mode. When disabled (default) the whole query is one fuzzy term.
     */
    public FuzzyPicker<T> grammar(boolean grammar) {
        this.grammar = grammar;
        this.lastQuery = null;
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
        if (sort) {
            List<T> nonNull = source.stream().filter(item -> toText.apply(item) != null).toList();
            return active.rank(q, nonNull, toText);
        }
        List<FuzzyMatcher.Scored<T>> result = new ArrayList<>();
        for (T item : source) {
            String text = toText.apply(item);
            if (text == null) {
                continue;
            }
            active.match(q, text)
                    .ifPresent(m -> result.add(new FuzzyMatcher.Scored<>(item, m)));
        }
        return result;
    }

    private FuzzyMatcher effectiveMatcher() {
        if (!grammar) {
            return matcher;
        }
        if (grammarMatcher == null) {
            grammarMatcher = new GrammarMatcher(matcher, caseMode);
        }
        return grammarMatcher;
    }

    private StyledElement<?> renderRow(FuzzyMatcher.Scored<T> scored) {
        String label = toText.apply(scored.item());
        String marker = multiSelect
                ? (toggled.contains(scored.item()) ? selectedMarker : unselectedMarker)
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
        return 1 + (header.isEmpty() ? 0 : 1)
                + (inputBorder ? 2 : 0)
                + (listBorder ? 2 : 0);
    }

    @Override
    public Size preferredSize(int availableWidth, int availableHeight, RenderContext context) {
        int h = listHeight != null ? listHeight + fixedRows() : height;
        return Size.of(availableWidth, h);
    }

    @Override
    protected void renderContent(Frame frame, Rect area, RenderContext context) {
        // Resolve styles through CSS child selectors (FuzzyPicker-*) before rendering.
        effectiveMatchStyle = resolveEffectiveStyle(context, "match", matchStyle, DEFAULT_MATCH_STYLE);
        effectivePromptStyle = resolveEffectiveStyle(context, "prompt", promptStyle, DEFAULT_PROMPT_STYLE);
        effectivePlaceholderStyle =
                resolveEffectiveStyle(context, "placeholder", placeholderStyle, DEFAULT_PLACEHOLDER_STYLE);
        effectiveHeaderStyle = resolveEffectiveStyle(context, "header", headerStyle, DEFAULT_HEADER_STYLE);
        effectiveCounterStyle = resolveEffectiveStyle(context, "counter", counterStyle, DEFAULT_COUNTER_STYLE);
        refilterIfNeeded();

        context.renderChild(buildLayout(), frame, area);
    }

    private StyledElement<?> buildLayout() {
        StyledElement<?> queryRow = buildQueryRow();
        StyledElement<?> results = buildResultsArea();

        if (!previewEnabled()) {
            List<Element> rows = new ArrayList<>();
            if (!header.isEmpty()) {
                rows.add(text(header).style(effectiveHeaderStyle).constraint(Constraint.length(1)));
            }
            if (reverse) {
                rows.add(results);
                rows.add(queryRow);
            } else {
                rows.add(queryRow);
                rows.add(results);
            }
            return column(rows.toArray(new Element[0]));
        }

        StyledElement<?> pane = previewPane();

        if (previewPosition == PreviewPosition.BOTTOM) {
            List<Element> rows = new ArrayList<>();
            if (!header.isEmpty()) {
                rows.add(text(header).style(effectiveHeaderStyle).constraint(Constraint.length(1)));
            }
            if (reverse) {
                rows.add(results.constraint(Constraint.fill()));
                rows.add(queryRow);
            } else {
                rows.add(queryRow);
                rows.add(results.constraint(Constraint.fill()));
            }
            rows.add(pane.constraint(previewSize));
            return column(rows.toArray(new Element[0]));
        }

        // RIGHT (default): query row is full-width above the horizontal split
        List<Element> outerRows = new ArrayList<>();
        if (!header.isEmpty()) {
            outerRows.add(text(header).style(effectiveHeaderStyle).constraint(Constraint.length(1)));
        }
        StyledElement<?> splitRow = row(
                results.constraint(Constraint.fill()),
                pane.constraint(previewSize)
        ).constraint(Constraint.fill());

        if (reverse) {
            outerRows.add(splitRow);
            outerRows.add(queryRow);
        } else {
            outerRows.add(queryRow);
            outerRows.add(splitRow);
        }
        return column(outerRows.toArray(new Element[0]));
    }

    private StyledElement<?> buildQueryRow() {
        TextInputElement input = new TextInputElement(query)
                .placeholder(placeholder)
                .placeholderStyle(effectivePlaceholderStyle)
                .focusable(false)
                .cursorRequiresFocus(false);

        StyledElement<?> rawQueryRow = showCounter
                ? row(text(prompt).style(effectivePromptStyle), input,
                        text(counterText()).style(effectiveCounterStyle)).constraint(Constraint.length(1))
                : row(text(prompt).style(effectivePromptStyle), input).constraint(Constraint.length(1));

        return inputBorder ? wrapInBorder(rawQueryRow) : rawQueryRow;
    }

    private StyledElement<?> buildResultsArea() {
        StyledElement<?> rawResults = resultsArea();
        return listBorder ? wrapInBorder(rawResults) : rawResults;
    }

    private Panel wrapInBorder(StyledElement<?> inner) {
        Panel panel = panel(inner).rounded();
        if (borderColor != null) {
            panel.borderColor(borderColor);
        }
        return panel;
    }

    private StyledElement<?> resultsArea() {
        if (filtered.isEmpty() && !query.text().isEmpty() && !noMatchText.isEmpty()) {
            return text(noMatchText);
        }
        return list;
    }

    private String counterText() {
        return "  " + filtered.size() + "/" + source.size();
    }

    private boolean previewEnabled() {
        return preview != null && previewPosition != PreviewPosition.NONE;
    }

    private StyledElement<?> previewPane() {
        String content = selection().map(preview).orElse("");
        StyledElement<?> body = previewMarkdown
                ? markupText(MarkdownRenderer.render(content))
                : richText(content);
        if (!previewBorder) {
            return body;
        }
        Panel panel = previewTitle.isEmpty() ? panel(body) : panel(previewTitle, body);
        return panel.rounded();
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
        if (multiSelect && event.isKey(KeyCode.TAB)) {
            toggleCurrent();
            return EventResult.HANDLED;
        }
        if (event.isConfirm()) {
            confirm();
            return EventResult.HANDLED;
        }
        if (event.isCancel()) {
            if (multiSelect && !toggled.isEmpty()) {
                toggled.clear();
                return EventResult.HANDLED;
            }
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
        Bindings runBindings = multiSelect
                ? BindingSets.defaults().toBuilder().unbind("focusNext").build()
                : BindingSets.defaults();
        try (InlineToolkitRunner runner = InlineToolkitRunner.builder(height)
                .clearOnClose(true)
                .bindings(runBindings)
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
