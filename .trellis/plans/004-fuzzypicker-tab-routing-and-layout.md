---
id: "004"
title: "FuzzyPicker — Fix TAB routing via EventRouter and RIGHT preview layout"
status: done
created: 2026-06-26
tdd_baseline_hash: 4a028b5871f6170a154f16cbf4d279ffaaddf9a0
tdd_commit_hash: 2422d260459575be29fa11a212147f3b8d40c34a
---

## Root Cause

**Bug 1 (multiselect TAB):** `EventRouter.routeKeyEvent()` checks `event.isFocusNext()`
(TAB via default bindings) *before* dispatching to any element. When only one focusable exists,
`focusManager.focusNext()` returns `false` and EventRouter returns `UNHANDLED` — without ever
calling `handleKeyEvent()` on FuzzyPicker. The existing `tab_togglesItem_whenEmbeddedInColumn`
test passes because it calls `handleKeyEvent()` directly, bypassing EventRouter.

Fix: unbind "focusNext" from TAB in the `Bindings` passed to `InlineToolkitRunner` when
`multiSelect=true`. With focusNext unbound, TAB falls through EventRouter's focus-cycling branch
and reaches the focused element where `event.isKey(KeyCode.TAB)` catches it. Single-select
behavior is unchanged (no unbind in that path).

**Bug 2 (RIGHT preview layout):** `withPreview()` wraps the entire assembled main column
(header + query + results) in a `row()` with the preview pane. Query is squished into the
left partition. Desired: header and query full-width, results | preview split below.

Fix: replace `buildMainColumn()` + `withPreview()` with a unified `buildLayout()`:
- RIGHT: `column(header?, queryRow, row(results.fill(), preview).fill())`
- BOTTOM: `column(header?, queryRow, results.fill(), preview)` — unchanged behavior
- NONE: `column(header?, queryRow, results)` — unchanged behavior
- `reverse=true` respected in all branches

**Bug 3 (fixedRows — pre-existing, noted in STATE.md):** `fixedRows()` counts only the header
and query rows; it does not add the 2 rows (top+bottom border lines) from `inputBorder=true` or
`listBorder=true`. `preferredSize()` underreports height when `visibleItems()` is combined with
borders. Fix: `1 + (header ? 1 : 0) + (inputBorder ? 2 : 0) + (listBorder ? 2 : 0)`.

## Tasks

1. [x] `garnish/src/test/java/dev/uilab/garnish/picker/FuzzyPickerTest.java` — TDD: add tests:
   - `tab_withUnboundFocusNext_isHandledByPicker` — build `KeyEvent(TAB)` with bindings where
     "focusNext" is unbound; assert `isFocusNext()=false` and `isKey(TAB)=true`; dispatch to
     multiSelect picker; assert item is toggled. Proves the fix approach works end-to-end.
   - `previewRight_queryRowIsFullWidth` — render picker at width 80 with RIGHT preview; walk
     row 0 in the Buffer; assert no panel-border characters (╭ ╮ │) appear there. Query must
     span the full width before the split row.
   - `previewRight_resultAndPreviewRenderedInBodyRows` — render with RIGHT preview; assert
     preview text appears in rows > 0 of the right-half columns.
   - `visibleItems_withInputBorder_heightAccountsForBorderRows` — `.visibleItems(5).inputBorder(true)`;
     assert `preferredSize(80, 20, ctx).height() == 8` (5 list + 1 query + 2 border = 8).

2. [x] `garnish/src/main/java/dev/uilab/garnish/picker/FuzzyPicker.java` — Bug 1: in
   `runResult()`, build Bindings with "focusNext" unbound when multiSelect=true and pass via
   `InlineToolkitRunner.builder(height).clearOnClose(true).bindings(bindings).build()`.
   Add imports: `dev.tamboui.tui.bindings.BindingSets`, `dev.tamboui.tui.bindings.Bindings`.

3. [x] `garnish/src/main/java/dev/uilab/garnish/picker/FuzzyPicker.java` — Bug 2: replace
   `buildMainColumn()` + `withPreview()` with unified `buildLayout()`. Extract helpers
   `buildQueryRow()` and `buildResultsArea()` from the old `buildMainColumn()`. For RIGHT:
   `column(header?, queryRow, row(results.fill(), preview.previewSize).fill())`. BOTTOM and
   NONE unchanged. Respect `reverse` in all branches.

4. [x] `garnish/src/main/java/dev/uilab/garnish/picker/FuzzyPicker.java` — Bug 3: fix
   `fixedRows()` to add 2 rows per enabled border (inputBorder, listBorder).

5. [x] `garnish-demo/src/main/java/dev/uilab/garnish/demo/InlineDemo.java` — override
   `configure(int height)` to return a config with bindings where "focusNext" is unbound
   from TAB. Needed because InlineDemo uses `InlineApp` infrastructure (not `runResult()`),
   so the fix in task 2 does not cover it.
   Add imports: `dev.tamboui.tui.InlineTuiConfig`, `dev.tamboui.tui.bindings.BindingSets`,
   `dev.tamboui.tui.bindings.Bindings`.

## Done When

- `mvn verify -pl garnish -am` exits 0, all tests green (200+ tests)
- `tab_withUnboundFocusNext_isHandledByPicker` passes — proves EventRouter fix approach
- `previewRight_queryRowIsFullWidth` passes — proves layout fix
- `visibleItems_withInputBorder_heightAccountsForBorderRows` passes — proves fixedRows fix
- Demo compiles: `mvn -pl garnish-demo -am package` exits 0
- Manual smoke: pressing TAB marks items; query spans full terminal width

## Must Haves

- TAB unbind only applied when `multiSelect=true` — single-select unaffected
- Layout fix must not change BOTTOM or NONE preview behavior
- `reverse=true` must still work in all preview positions
- All 200+ existing tests remain green
- No new public API (Bindings wiring is internal to runResult + configure override)
