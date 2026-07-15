# garnish — Vision

## Purpose
Personal Tamboui component library. FuzzyPicker is the first component; others will follow.

## Target User
Developers building TUI applications with Tamboui who want inline fzf-style fuzzy selection. Primary use: command selectors, branch pickers, log filtering in CLI tools, interactive REPL/shell features.

## Principles
1. **Fidelity to fzf:** Clean-room port of fzf v2 algorithm; exact-order parity, predictable results users know from their shell.
2. **Composable, not modal:** Embeds as a normal Tamboui element in layouts; no alternate screen required.
3. **Unicode-aware by default:** All matching and highlighting operate on code points, not UTF-16 chars.
4. **Separation of configuration from runtime:** `PickerConfig<T>` carries all presentation and behaviour settings; `FuzzyPicker<T>` owns only runtime state (query, filter cache, selection). Configuration can be built independently and reused or shared.
5. **GraalVM native-first:** No subprocess, no C interop — compiles to native image trivially.

## Non-Goals
1. No interactive preview that modifies backend state — preview is read-only text.
2. No pluggable rendering beyond CSS + PickerTheme — styling stays in Tamboui's model.
3. No readline history or query undo — query is a single TextInputState.
4. No plugin system — grammar terms are sealed and fixed; extensibility via FuzzyMatcher interface.

## Constraints
- Depends on tamboui-toolkit (currently SNAPSHOT; blocks Maven Central until tamboui GA).
- Case-mode is global to the matcher, not per-term.
- Positions are code-point indexed; callers needing UTF-16 offsets map back themselves.
- Multi-select toggled set survives query changes (by design, matching fzf) but not across runs.
