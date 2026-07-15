---
id: "003"
title: "FuzzyPicker UI Polish — Multi-select Fix, Icons, Bordered Layout, Markdown Preview"
status: done
created: 2026-06-26
---

## Tasks

1. [x] `garnish/src/main/java/dev/uilab/garnish/picker/FuzzyPicker.java` — Fix multi-select TAB bug: root cause is InlineApp/column focus manager consuming `isFocusNext()` before dispatching to child. Fix by intercepting TAB via raw keycode check (not gated on `isFocusNext()`), only in multiSelect=true mode, inside the `focused` guard.

2. [x] `garnish/src/main/java/dev/uilab/garnish/theme/PickerIcons.java` — NEW: `PickerIcons` record with `pointer`, `selectedMarker`, `unselectedMarker` fields. Factory methods: `defaults()`, `minimal()` (ASCII), `nerd()` (Nerd Font). Null fields = keep current. Mirrors PickerTheme pattern.

3. [x] `garnish/src/main/java/dev/uilab/garnish/picker/FuzzyPicker.java` — Add `.icons(PickerIcons)` fluent method (non-null fields override current state). Add `.visibleItems(int n)` that stores `listHeight`; `preferredSize()` becomes `listHeight + fixedRows()` (1 for query row + 1 if header present).

4. [x] `garnish/src/main/java/dev/uilab/garnish/picker/FuzzyPicker.java` — Bordered layout: add `.inputBorder(boolean)`, `.listBorder(boolean)`, `.borderColor(Color)`. In `buildMainColumn()`: wrap query row in Panel when `inputBorder=true`, wrap results area when `listBorder=true`. Both use `rounded()` and configured color. Add `.previewWidth(int percent)` → `previewSize(Constraint.percentage(percent))`.

5. [x] `garnish/src/main/java/dev/uilab/garnish/picker/MarkdownRenderer.java` — NEW: package-private utility. `render(String md)` converts CommonMark → Tamboui markup: `**bold**` → `[bold]`, `*italic*` → `[dim]`, backtick code → `[bold][dim]`, `# Heading` → `[bold]`, `---` → rule. Escapes stray `[`. Add `.previewMarkdown(boolean)` to FuzzyPicker; apply in `previewPane()` when enabled.

6. [x] `garnish/src/test/java/dev/uilab/garnish/picker/FuzzyPickerTest.java` — New tests: TAB works in column layout (simulate parent dispatch); `.icons(PickerIcons.minimal())`; `.visibleItems(5)` → height 6; `.inputBorder(true)/.listBorder(true)` produce border chars in Buffer; `.previewWidth(40)`.

7. [x] `garnish/src/test/java/dev/uilab/garnish/picker/MarkdownRendererTest.java` — NEW: tests for MarkdownRenderer.render() covering bold, italic, inline code, heading, rule, bracket escape.

8. [x] `garnish-demo/src/main/java/dev/uilab/garnish/demo/InlineDemo.java` — Enable `.inputBorder(true).listBorder(true).previewMarkdown(true)`, set `.previewWidth(45)`, markdown-format preview text.

9. [x] `garnish/README.md` — Document new APIs: `.icons()`, `.visibleItems()`, `.inputBorder()`, `.listBorder()`, `.borderColor()`, `.previewMarkdown()`, `.previewWidth()`. Note pre-existing `.placeholder()`, `.pointer()`, `.markers()`. Add PickerIcons to config table.

## Done When

- `mvn verify -pl garnish -am` exits 0 with all tests green
- `MarkdownRendererTest` covers bold, italic, code, heading, rule, bracket escape — all pass
- Multi-select TAB test simulating embedded-in-column dispatch passes
- `.visibleItems(5)` test: `preferredSize(80, 20, ctx).height()` == 6
- Buffer render test: `.inputBorder(true)` produces `─` or `│` in rendered Buffer
- Buffer render test: `.listBorder(true)` produces border chars wrapping the list area
- Demo compiles: `mvn -pl garnish-demo -am package` exits 0

## Must Haves

- `PickerIcons` in `dev.uilab.garnish.theme`
- `MarkdownRenderer` package-private in `dev.uilab.garnish.picker`
- `.inputBorder()` and `.listBorder()` default to `false` (backward compat)
- TAB fix must not change single-select behavior
- All new public methods return `FuzzyPicker<T>` (fluent)
