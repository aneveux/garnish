---
id: "006"
title: "Extract PickerConfig — replace FuzzyPicker fluent API"
status: done
created: 2026-06-29
tdd_baseline_hash: 28c6cd161f83d310996df1e031604055c684ab95
tdd_commit_hash: d51aa174fb5de1e205d00d79580509f70765d82d
---

## Tasks

1. [x] `garnish/src/main/java/me/neveux/garnish/picker/PickerConfig.java` — Create new public
   class with all ~25 config fields (prompt, placeholder, height, sort, multiSelect, grammar,
   reverse, showCounter, header, noMatchText, selectedMarker, unselectedMarker, preview,
   previewPosition, previewSize, previewTitle, previewBorder, previewMarkdown, listHeight,
   inputBorder, listBorder, borderColor, matchStyle, promptStyle, placeholderStyle, headerStyle,
   counterStyle, caseMode, matcher, onSelect, onSelectMany, onCancel) moved from FuzzyPicker.
   Same fluent setter methods, same null-guards. Add static `defaults()` factory. Full Javadoc
   on class and all public methods.

2. [x] `garnish/src/main/java/me/neveux/garnish/picker/FuzzyPicker.java` — Remove all config
   fields and fluent setter methods (keep only runtime state: query, list, toggled,
   grammarMatcher cache, filter cache, effective style fields). Constructor becomes
   `FuzzyPicker(List<T> items, Function<T,String> toText, PickerConfig<T> config)`. All
   internal references to config fields read from `config.field()`. `runResult()` saves/restores
   callbacks on the config object (same save-restore pattern, targets `config` instead of `this`).

3. [x] `garnish/src/main/java/me/neveux/garnish/picker/Garnish.java` — Add
   `fuzzyPicker(List<T>, Function<T,String>, PickerConfig<T>)` and
   `fuzzyPicker(List<String>, PickerConfig<String>)` overloads. Update existing 2-arg methods
   to pass `PickerConfig.defaults()` internally.

4. [x] `garnish-demo/src/main/java/me/neveux/garnish/demo/InlineDemo.java` — Rewrite picker
   construction to use `PickerConfig`. Functionality unchanged; only how config is expressed.

5. [x] `garnish/src/test/java/me/neveux/garnish/picker/FuzzyPickerTest.java` — Update all
   test picker construction to use `PickerConfig` (either via `PickerConfig.defaults()` +
   setters, or explicit config objects for tests that set specific options).

6. [x] `garnish/src/test/java/me/neveux/garnish/picker/FuzzyPickerEdgeCaseTest.java` — Same
   as task 5.

7. [x] `garnish/src/test/java/me/neveux/garnish/picker/GarnishTest.java` — Add tests for the
   new PickerConfig-accepting overloads.

8. [x] `VISION.md` — Update principle 4: replace "flat configuration API" with a principle
   reflecting the PickerConfig builder separation (config object separates presentation
   concerns from the widget's runtime identity).

9. [x] `ARCHITECTURE.md` — Add `PickerConfig<T>` to the layer 3 public API surface alongside
   FuzzyPicker; note it as the configuration carrier.

## Done When

- `JAVA_HOME=$(mise where java@25.0.2) mvn verify` exits 0 (all tests pass, zero regressions)
- `PickerConfig` is a public, fully Javadoc'd class in `me.neveux.garnish.picker`
- `FuzzyPicker` constructor signature is `FuzzyPicker(List<T>, Function<T,String>, PickerConfig<T>)`
  and the class contains no fluent setter methods for config (prompt, height, sort, etc.)
- `Garnish.fuzzyPicker(items, toText, config)` overload exists and compiles
- `InlineDemo` compiles and uses `PickerConfig` for all configuration
- `VISION.md` principle 4 updated to reflect the new design

## Notes

- **VISION.md misalignment**: former principle 4 stated "flat configuration API." This change
  replaces the flat fluent API with a PickerConfig carrier. User confirmed: proceed and update
  VISION.md. Consider adding ADR-006 to DECISIONS.md documenting this choice.
- This is a **breaking public API change** — all callers of FuzzyPicker's fluent setters must
  migrate to PickerConfig.
