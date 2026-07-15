/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.picker;

import dev.tamboui.layout.Constraint;
import dev.tamboui.style.Color;
import dev.tamboui.style.Style;
import dev.tamboui.widgets.common.ScrollBarPolicy;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import me.neveux.garnish.fuzzy.CaseMode;
import me.neveux.garnish.fuzzy.FuzzyMatcher;
import me.neveux.garnish.fuzzy.FzfV2Matcher;
import me.neveux.garnish.theme.PickerTheme;

/**
 * Carries all presentation and behaviour configuration for a {@link FuzzyPicker}.
 *
 * <p>Separates the picker's static configuration (prompt text, colours, callbacks, etc.) from its
 * runtime identity (the query state, filter cache, and result list). Pass an instance to {@link
 * Garnish#fuzzyPicker(List, Function, PickerConfig)} or configure one separately:
 *
 * <pre>{@code
 * PickerConfig<Branch> config = PickerConfig.<Branch>defaults()
 *     .prompt("❯ ")
 *     .placeholder("Filter branches…")
 *     .multiSelect(true)
 *     .onSelectMany(this::onChoose);
 *
 * FuzzyPicker<Branch> picker = Garnish.fuzzyPicker(branches, Branch::name, config);
 * }</pre>
 *
 * <p>All fluent setter methods normalise {@code null} arguments to safe defaults; they never store
 * raw {@code null}.
 *
 * @param <T> the item type of the associated picker
 */
public final class PickerConfig<T> {

  private String prompt = "> ";
  private String placeholder = "";
  private int height = 10;
  private Style matchStyle;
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
  private Integer listHeight;
  private boolean inputBorder = false;
  private boolean listBorder = false;
  private Color borderColor = null;
  private boolean previewMarkdown = false;
  private FuzzyMatcher matcher;
  private CaseMode caseMode = CaseMode.SMART;
  private Color highlightColor = Color.CYAN;
  private String pointer = "▶ ";
  private ScrollBarPolicy scrollbar = ScrollBarPolicy.AS_NEEDED;
  private Color scrollbarThumbColor;
  private String query = "";
  private Consumer<T> onSelect = item -> {};
  private Consumer<List<T>> onSelectMany = items -> {};
  private Runnable onCancel = () -> {};

  private PickerConfig() {
    this.matcher = new FzfV2Matcher(caseMode);
  }

  /**
   * Returns a new {@code PickerConfig} with the same defaults as {@link FuzzyPicker} uses out of
   * the box: {@code "> "} prompt, empty placeholder, height 10, sort enabled, single-select, no
   * grammar, {@link CaseMode#SMART} case mode.
   *
   * @param <T> the item type of the associated picker
   * @return a new default config instance
   */
  public static <T> PickerConfig<T> defaults() {
    return new PickerConfig<>();
  }

  // ── accessors ──────────────────────────────────────────────────────────────

  /** {@return the prompt string shown before the query field} */
  public String prompt() {
    return prompt;
  }

  /** {@return the placeholder string shown when the query is empty} */
  public String placeholder() {
    return placeholder;
  }

  /** {@return the initial inline height in lines} */
  public int height() {
    return height;
  }

  /**
   * {@return the style applied to matched characters within a row, or {@code null} if unset (falls
   * back to CSS then built-in default)}
   */
  public Style matchStyle() {
    return matchStyle;
  }

  /** {@return the style applied to the prompt text, or {@code null} if unset} */
  public Style promptStyle() {
    return promptStyle;
  }

  /** {@return the style applied to the placeholder text, or {@code null} if unset} */
  public Style placeholderStyle() {
    return placeholderStyle;
  }

  /** {@return the style applied to the header line, or {@code null} if unset} */
  public Style headerStyle() {
    return headerStyle;
  }

  /** {@return the style applied to the matched/total counter, or {@code null} if unset} */
  public Style counterStyle() {
    return counterStyle;
  }

  /** {@return {@code true} if results are ranked by match score (default)} */
  public boolean sort() {
    return sort;
  }

  /** {@return {@code true} if multi-select mode is enabled} */
  public boolean multiSelect() {
    return multiSelect;
  }

  /** {@return {@code true} if fzf query grammar is enabled} */
  public boolean grammar() {
    return grammar;
  }

  /** {@return {@code true} if the list is rendered above the query row} */
  public boolean reverse() {
    return reverse;
  }

  /** {@return {@code true} if the matched/total counter badge is shown} */
  public boolean showCounter() {
    return showCounter;
  }

  /** {@return the header line shown above the query (empty string means hidden)} */
  public String header() {
    return header;
  }

  /** {@return the message shown when no items match the query} */
  public String noMatchText() {
    return noMatchText;
  }

  /** {@return the marker symbol prepended to toggled rows in multi-select mode} */
  public String selectedMarker() {
    return selectedMarker;
  }

  /** {@return the marker symbol prepended to untoggled rows in multi-select mode} */
  public String unselectedMarker() {
    return unselectedMarker;
  }

  /** {@return the preview text provider, or {@code null} if no preview is configured} */
  public Function<T, String> preview() {
    return preview;
  }

  /** {@return the position of the preview pane} */
  public PreviewPosition previewPosition() {
    return previewPosition;
  }

  /** {@return the size constraint of the preview pane split} */
  public Constraint previewSize() {
    return previewSize;
  }

  /** {@return the border title of the preview pane} */
  public String previewTitle() {
    return previewTitle;
  }

  /** {@return {@code true} if the preview pane is wrapped in a rounded border} */
  public boolean previewBorder() {
    return previewBorder;
  }

  /**
   * {@return the explicit list height set via {@link #visibleItems(int)}, or {@code null} if not
   * set (the picker falls back to {@link #height()})}
   */
  public Integer listHeight() {
    return listHeight;
  }

  /** {@return {@code true} if the query row is wrapped in a rounded border} */
  public boolean inputBorder() {
    return inputBorder;
  }

  /** {@return {@code true} if the results list is wrapped in a rounded border} */
  public boolean listBorder() {
    return listBorder;
  }

  /**
   * {@return the border color applied to both the input and list borders, or {@code null} if unset}
   */
  public Color borderColor() {
    return borderColor;
  }

  /** {@return {@code true} if preview content is rendered as CommonMark/GFM markdown} */
  public boolean previewMarkdown() {
    return previewMarkdown;
  }

  /** {@return the {@link FuzzyMatcher} used to rank candidates} */
  public FuzzyMatcher matcher() {
    return matcher;
  }

  /** {@return the case-comparison mode} */
  public CaseMode caseMode() {
    return caseMode;
  }

  /** {@return the color applied to the highlighted (selected) row} */
  public Color highlightColor() {
    return highlightColor;
  }

  /** {@return the pointer symbol shown before the highlighted row} */
  public String pointer() {
    return pointer;
  }

  /** {@return the result-list scrollbar policy} */
  public ScrollBarPolicy scrollbar() {
    return scrollbar;
  }

  /** {@return the scrollbar thumb color, or {@code null} if unset} */
  public Color scrollbarThumbColor() {
    return scrollbarThumbColor;
  }

  /** {@return the initial query text the picker is seeded with} */
  public String query() {
    return query;
  }

  /** {@return the callback invoked with the chosen item on single-select confirm} */
  public Consumer<T> onSelect() {
    return onSelect;
  }

  /** {@return the callback invoked with all chosen items on multi-select confirm} */
  public Consumer<List<T>> onSelectMany() {
    return onSelectMany;
  }

  /** {@return the callback invoked when the user cancels (Esc)} */
  public Runnable onCancel() {
    return onCancel;
  }

  // ── fluent setters ─────────────────────────────────────────────────────────

  /**
   * Sets the prompt shown before the query (default {@code "> "}).
   *
   * @param prompt the prompt string; {@code null} is normalised to {@code ""}
   * @return {@code this}
   */
  public PickerConfig<T> prompt(String prompt) {
    this.prompt = prompt != null ? prompt : "";
    return this;
  }

  /**
   * Sets the placeholder shown when the query is empty.
   *
   * @param placeholder the placeholder string; {@code null} is normalised to {@code ""}
   * @return {@code this}
   */
  public PickerConfig<T> placeholder(String placeholder) {
    this.placeholder = placeholder != null ? placeholder : "";
    return this;
  }

  /**
   * Sets the initial inline height in lines; the display may grow beyond it. Clamped to a minimum
   * of 2.
   *
   * @param height the desired height in lines
   * @return {@code this}
   */
  public PickerConfig<T> height(int height) {
    this.height = Math.max(2, height);
    return this;
  }

  /**
   * Sets the style applied to matched characters within a row. Passing {@code null} clears the
   * programmatic style so CSS ({@code FuzzyPicker-match}) can apply.
   *
   * @param style the match style, or {@code null} to defer to CSS
   * @return {@code this}
   */
  public PickerConfig<T> matchStyle(Style style) {
    this.matchStyle = style;
    return this;
  }

  /**
   * Sets the style applied to the prompt text.
   *
   * @param style the prompt style, or {@code null} to defer to CSS
   * @return {@code this}
   */
  public PickerConfig<T> promptStyle(Style style) {
    this.promptStyle = style;
    return this;
  }

  /**
   * Sets the style applied to the placeholder text.
   *
   * @param style the placeholder style, or {@code null} to defer to CSS
   * @return {@code this}
   */
  public PickerConfig<T> placeholderStyle(Style style) {
    this.placeholderStyle = style;
    return this;
  }

  /**
   * Sets the style applied to the header line.
   *
   * @param style the header style, or {@code null} to defer to CSS
   * @return {@code this}
   */
  public PickerConfig<T> headerStyle(Style style) {
    this.headerStyle = style;
    return this;
  }

  /**
   * Sets the style applied to the matched/total counter.
   *
   * @param style the counter style, or {@code null} to defer to CSS
   * @return {@code this}
   */
  public PickerConfig<T> counterStyle(Style style) {
    this.counterStyle = style;
    return this;
  }

  /**
   * Controls result ordering. When {@code true} (default) results are ranked by match score; when
   * {@code false} they keep input order and the query only filters.
   *
   * @param sort {@code true} to rank by score
   * @return {@code this}
   */
  public PickerConfig<T> sort(boolean sort) {
    this.sort = sort;
    return this;
  }

  /**
   * Enables multi-select mode. Tab toggles the highlighted item; Enter confirms the toggled set.
   *
   * @param multiSelect {@code true} to enable multi-select
   * @return {@code this}
   */
  public PickerConfig<T> multiSelect(boolean multiSelect) {
    this.multiSelect = multiSelect;
    return this;
  }

  /**
   * Enables fzf query grammar: space-separated terms are ANDed, {@code |} ORs them, {@code 'exact},
   * {@code ^prefix}, {@code suffix$}, and {@code !negate} select the match mode.
   *
   * @param grammar {@code true} to enable grammar parsing
   * @return {@code this}
   */
  public PickerConfig<T> grammar(boolean grammar) {
    this.grammar = grammar;
    return this;
  }

  /**
   * Renders the list above the query instead of below it.
   *
   * @param reverse {@code true} to reverse the layout
   * @return {@code this}
   */
  public PickerConfig<T> reverse(boolean reverse) {
    this.reverse = reverse;
    return this;
  }

  /**
   * Shows a {@code matched/total} counter beside the prompt.
   *
   * @param showCounter {@code true} to show the counter
   * @return {@code this}
   */
  public PickerConfig<T> showCounter(boolean showCounter) {
    this.showCounter = showCounter;
    return this;
  }

  /**
   * Sets a header line shown above the query (empty string hides it).
   *
   * @param header the header text; {@code null} is normalised to {@code ""}
   * @return {@code this}
   */
  public PickerConfig<T> header(String header) {
    this.header = header != null ? header : "";
    return this;
  }

  /**
   * Sets the message shown in place of the list when nothing matches.
   *
   * @param noMatchText the no-match message; {@code null} is normalised to {@code ""}
   * @return {@code this}
   */
  public PickerConfig<T> noMatchText(String noMatchText) {
    this.noMatchText = noMatchText != null ? noMatchText : "";
    return this;
  }

  /**
   * Sets the multi-select markers for toggled and untoggled rows.
   *
   * @param selected the marker for toggled items; {@code null} is normalised to {@code ""}
   * @param unselected the marker for untoggled items; {@code null} is normalised to {@code ""}
   * @return {@code this}
   */
  public PickerConfig<T> markers(String selected, String unselected) {
    this.selectedMarker = selected != null ? selected : "";
    this.unselectedMarker = unselected != null ? unselected : "";
    return this;
  }

  /**
   * Shows a preview of the highlighted item rendered from the given text provider. Passing {@code
   * null} disables the preview.
   *
   * @param preview the preview text provider, or {@code null} to disable
   * @return {@code this}
   */
  public PickerConfig<T> preview(Function<T, String> preview) {
    this.preview = preview;
    return this;
  }

  /**
   * Sets where the preview pane sits (default {@link PreviewPosition#RIGHT}).
   *
   * @param position the preview position; {@code null} resets to {@link PreviewPosition#RIGHT}
   * @return {@code this}
   */
  public PickerConfig<T> previewPosition(PreviewPosition position) {
    this.previewPosition = position != null ? position : PreviewPosition.RIGHT;
    return this;
  }

  /**
   * Sets the preview pane's split size (default 50%).
   *
   * @param size the size constraint; {@code null} resets to 50%
   * @return {@code this}
   */
  public PickerConfig<T> previewSize(Constraint size) {
    this.previewSize = size != null ? size : Constraint.percentage(50);
    return this;
  }

  /**
   * Sets the preview pane's border title.
   *
   * @param title the border title; {@code null} is normalised to {@code ""}
   * @return {@code this}
   */
  public PickerConfig<T> previewTitle(String title) {
    this.previewTitle = title != null ? title : "";
    return this;
  }

  /**
   * Controls whether the preview pane is wrapped in a border (default {@code true}).
   *
   * @param previewBorder {@code true} to show the preview border
   * @return {@code this}
   */
  public PickerConfig<T> previewBorder(boolean previewBorder) {
    this.previewBorder = previewBorder;
    return this;
  }

  /**
   * Sets the number of visible list rows. When set, the picker's preferred height is {@code
   * visibleItems + fixedRows()} rather than the configured {@link #height()}.
   *
   * @param n the number of list rows to show
   * @return {@code this}
   */
  public PickerConfig<T> visibleItems(int n) {
    this.listHeight = Math.max(1, n);
    return this;
  }

  /**
   * Wraps the query row in a rounded border panel when {@code true}.
   *
   * @param inputBorder {@code true} to show the input border
   * @return {@code this}
   */
  public PickerConfig<T> inputBorder(boolean inputBorder) {
    this.inputBorder = inputBorder;
    return this;
  }

  /**
   * Wraps the results list in a rounded border panel when {@code true}.
   *
   * @param listBorder {@code true} to show the list border
   * @return {@code this}
   */
  public PickerConfig<T> listBorder(boolean listBorder) {
    this.listBorder = listBorder;
    return this;
  }

  /**
   * Sets the color applied to both the input and list borders.
   *
   * @param borderColor the border color, or {@code null} to use no explicit color
   * @return {@code this}
   */
  public PickerConfig<T> borderColor(Color borderColor) {
    this.borderColor = borderColor;
    return this;
  }

  /**
   * When {@code true}, preview content is rendered as CommonMark/GFM via Tamboui's {@code
   * MarkdownElement}.
   *
   * @param previewMarkdown {@code true} to render preview as markdown
   * @return {@code this}
   */
  public PickerConfig<T> previewMarkdown(boolean previewMarkdown) {
    this.previewMarkdown = previewMarkdown;
    return this;
  }

  /**
   * Convenience: sets the preview pane split to the given percentage. Delegates to {@link
   * #previewSize(Constraint)}.
   *
   * @param percent percentage of total width/height allocated to the preview pane
   * @return {@code this}
   */
  public PickerConfig<T> previewWidth(int percent) {
    return previewSize(Constraint.percentage(percent));
  }

  /**
   * Applies a {@link PickerTheme}. Each non-null field is set as an explicit style and wins over
   * CSS; null fields are left to CSS and the built-in defaults. Passing {@code null} resets every
   * themed style to unset. The row and scrollbar-thumb colors are only overridden when the theme
   * sets them — a {@code null} theme (or one leaving those fields unset) keeps the current {@link
   * #highlightColor()} and {@link #scrollbarThumbColor()}.
   *
   * @param theme the theme to apply, or {@code null} to reset
   * @return {@code this}
   */
  public PickerConfig<T> theme(PickerTheme theme) {
    PickerTheme t = theme != null ? theme : PickerTheme.defaults();
    this.promptStyle = t.prompt();
    this.placeholderStyle = t.placeholder();
    this.matchStyle = t.match();
    this.headerStyle = t.header();
    this.counterStyle = t.counter();
    if (t.selectedRow() != null) {
      this.highlightColor = t.selectedRow();
    }
    if (t.scrollbarThumb() != null) {
      this.scrollbarThumbColor = t.scrollbarThumb();
    }
    return this;
  }

  /**
   * Applies a {@link PickerIcons} preset. Each non-null field in the record overrides the
   * corresponding icon; null fields are left unchanged.
   *
   * @param icons the icons preset; {@code null} is ignored
   * @return {@code this}
   */
  public PickerConfig<T> icons(PickerIcons icons) {
    if (icons == null) {
      return this;
    }
    if (icons.pointer() != null) {
      this.pointer = icons.pointer();
    }
    if (icons.selectedMarker() != null || icons.unselectedMarker() != null) {
      markers(
          icons.selectedMarker() != null ? icons.selectedMarker() : selectedMarker,
          icons.unselectedMarker() != null ? icons.unselectedMarker() : unselectedMarker);
    }
    return this;
  }

  /**
   * Sets how character case is compared (default {@link CaseMode#SMART}).
   *
   * @param caseMode the case mode; {@code null} resets to {@link CaseMode#SMART}
   * @return {@code this}
   */
  public PickerConfig<T> caseMode(CaseMode caseMode) {
    this.caseMode = caseMode != null ? caseMode : CaseMode.SMART;
    this.matcher = new FzfV2Matcher(this.caseMode);
    return this;
  }

  /**
   * Replaces the matcher used for ranking.
   *
   * @param matcher the replacement matcher; {@code null} is ignored
   * @return {@code this}
   */
  public PickerConfig<T> matcher(FuzzyMatcher matcher) {
    if (matcher != null) {
      this.matcher = matcher;
    }
    return this;
  }

  /**
   * Sets the callback invoked with the chosen item on confirm.
   *
   * @param onSelect the select callback; {@code null} is normalised to a no-op
   * @return {@code this}
   */
  public PickerConfig<T> onSelect(Consumer<T> onSelect) {
    this.onSelect = onSelect != null ? onSelect : item -> {};
    return this;
  }

  /**
   * Sets the callback invoked with all chosen items on confirm in multi-select mode.
   *
   * @param onSelectMany the multi-select callback; {@code null} is normalised to a no-op
   * @return {@code this}
   */
  public PickerConfig<T> onSelectMany(Consumer<List<T>> onSelectMany) {
    this.onSelectMany = onSelectMany != null ? onSelectMany : items -> {};
    return this;
  }

  /**
   * Sets the callback invoked when the user cancels (Esc).
   *
   * @param onCancel the cancel callback; {@code null} is normalised to a no-op
   * @return {@code this}
   */
  public PickerConfig<T> onCancel(Runnable onCancel) {
    this.onCancel = onCancel != null ? onCancel : () -> {};
    return this;
  }

  /**
   * Sets the color of the highlighted (selected) row.
   *
   * @param color the highlight color, or {@code null} to use no explicit color
   * @return {@code this}
   */
  public PickerConfig<T> highlightColor(Color color) {
    this.highlightColor = color;
    return this;
  }

  /**
   * Sets the pointer symbol shown before the highlighted row (default {@code "▶ "}).
   *
   * @param pointer the pointer symbol; {@code null} is normalised to {@code ""}
   * @return {@code this}
   */
  public PickerConfig<T> pointer(String pointer) {
    this.pointer = pointer != null ? pointer : "";
    return this;
  }

  /**
   * Sets the result-list scrollbar policy.
   *
   * @param policy the scrollbar policy; {@code null} resets to {@link ScrollBarPolicy#AS_NEEDED}
   * @return {@code this}
   */
  public PickerConfig<T> scrollbar(ScrollBarPolicy policy) {
    this.scrollbar = policy != null ? policy : ScrollBarPolicy.AS_NEEDED;
    return this;
  }

  /**
   * Sets the scrollbar thumb color.
   *
   * @param color the thumb color, or {@code null} to use no explicit color
   * @return {@code this}
   */
  public PickerConfig<T> scrollbarThumbColor(Color color) {
    this.scrollbarThumbColor = color;
    return this;
  }

  /**
   * Seeds the initial query text the picker opens with.
   *
   * @param text the initial query text; {@code null} is normalised to {@code ""}
   * @return {@code this}
   */
  public PickerConfig<T> query(String text) {
    this.query = text != null ? text : "";
    return this;
  }
}
