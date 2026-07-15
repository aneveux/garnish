# garnish — Architecture

## Overview

Garnish is currently a one-component library; it is designed to hold more. The first component is `FuzzyPicker<T>`, a Tamboui element that displays a query input above a scrollable result list. On each keystroke, the query is matched against source items using a pluggable `FuzzyMatcher` (fzf v2 by default). Matched characters are highlighted; results are ranked, cached, and rendered row-by-row. Multi-select tracks a toggled set. The picker is composable into any Tamboui layout, or can run inline via blocking helpers (`run()`, `runMulti()`, `runResult()`).

## Layers

1. **fuzzy/** — Core matching algorithms
   - `FuzzyMatcher` (interface): Contract for ranking/filtering. Default impl: `FzfV2Matcher`.
   - `FzfV2Matcher`: Smith-Waterman DP with fzf v2 scoring constants.
   - `Scoring`: Constants and char classification (whitespace, delimiters, camelCase).
   - `MatchResult`: Record of (score, code-point positions).
   - `CaseMode`: Enum controlling case sensitivity (SMART/SENSITIVE/INSENSITIVE).

2. **fuzzy/grammar/** — Optional query syntax (opt-in via `.grammar(true)`)
   - `QueryParser`: Tokenizes and parses query into AND-of-OR groups of `Term`s.
   - `Term` (sealed interface): Fuzzy, Exact, Prefix, Suffix, Negate.
   - `GrammarMatcher`: Wraps any `FuzzyMatcher`; handles grammar operators.

3. **picker/** — UI component and public API
   - `PickerConfig<T>`: Configuration carrier — all ~25 presentation and behaviour settings (prompt, height, callbacks, preview, borders, styles, matcher, etc.). Fluent builder. Created via `PickerConfig.defaults()`.
   - `FuzzyPicker<T>`: The Tamboui element; owns runtime state (query, filter cache, toggled set) and rendering. Constructed with an immutable-by-convention `PickerConfig<T>` it reads from; it exposes no config setters, only runtime queries (`selection()`, `query()`, `matchCount()`, `toggledItems()`).
   - `Garnish`: Static factory (`fuzzyPicker(items, toText)`, `fuzzyPicker(items, toText, config)`).
   - `PickerResult<T>`: Outcome record (items, query, cancelled).
   - `PreviewPosition`: Enum for preview pane placement (RIGHT/BOTTOM/NONE).
   - `PickerIcons`: Record bundling icon overrides (pointer, selected/unselected markers); applied via `PickerConfig.icons()`.

4. **theme/** — Optional styling
   - `PickerTheme`: Record bundling Color/Style overrides.

## Module Map

```
picker/ (FuzzyPicker, Garnish)
  └─ depends on → fuzzy/ (FuzzyMatcher, FzfV2Matcher, MatchResult, CaseMode)
  └─ depends on → fuzzy/grammar/ (GrammarMatcher, QueryParser, Term) — only when grammar=true
  └─ depends on → theme/ (PickerTheme)
  └─ depends on → tamboui-toolkit (rendering, layout, events, terminal I/O)

fuzzy/grammar/
  └─ depends on → fuzzy/ (FuzzyMatcher interface, MatchResult)

fuzzy/ — no internal dependencies beyond JDK
```

## Data Flow

1. **Setup**: User creates `PickerConfig<T>` (via `PickerConfig.defaults()`) and configures it, or passes `PickerConfig.defaults()` implicitly. `Garnish.fuzzyPicker(items, toText, config)` wraps them in a `FuzzyPicker`. The picker reads all configuration from the config at construction (applying list-level settings such as `highlightColor`, `pointer`, and `scrollbar` to its `ListElement`, and seeding the query text) and again per render; it holds no config setters of its own.

2. **Render tick** (Tamboui calls `render()` on each frame):
   - `refilterIfNeeded()`: compare current query vs `lastQuery`. If changed, call `computeFiltered()`.
   - `computeFiltered()`: if grammar enabled, wrap matcher in `GrammarMatcher`. Call `effectiveMatcher().rank(query, source, toText)`. Returns `List<Scored<T>>` sorted by (score desc, length asc). Cache result.
   - Build layout: query row (prompt + input + optional counter) + result rows + optional preview pane.
   - `renderRow()` for each result: walk candidate by code points, apply match style at positions, prepend multi-select marker.

3. **Event handling** (Tamboui routes key events to focused element):
   - Arrow keys → move list selection
   - Tab (multi-select) → toggle current item in `toggled` set
   - Enter → `confirm()` → call `onSelect`/`onSelectMany` → quit runner
   - Esc → `onCancel()` → quit runner
   - Printable chars → forward to query input → triggers refilter on next tick

4. **Blocking helpers** (`run()`, `runMulti()`, `runResult()`): Create `InlineToolkitRunner`, wire callbacks, block until runner quits, return result.

## Boundaries

- **FuzzyMatcher interface**: The extension boundary. Implementations must be stateless. Consumers can swap matchers; grammar and term types are fixed to garnish's sealed model.
- **Tamboui owns all terminal I/O**: `FuzzyPicker` has no direct terminal access. All rendering delegated to Tamboui's layout engine (column, row, text, richText, ListElement, TextInputElement, Panel).
- **Configuration closure**: All config is captured before `run()`; no live-patching during a run. Exception: callbacks can be swapped before `run()`.
- **No query history**: Query is a single `TextInputState`. No readline history, no undo beyond what Tamboui's text input provides.
