---
id: "001"
title: "garnish v0.1.0 Release Prep"
status: done
created: 2026-06-25
wave_count: 5
tdd_baseline_hash: 36a56b5a8e38f4a32b117063163baa3515b77a2f
tdd_commit_hash: 058f71d0a783875db510f9adc1b6c050c86134a1
---

## Wave 1 — Critical Bug Fixes (independent files, parallelize)

1. [x] `garnish/src/main/java/dev/uilab/garnish/fuzzy/grammar/GrammarMatcher.java` — Fix `fold()` to use `Locale.ROOT` instead of default locale
2. [x] `garnish/src/main/java/dev/uilab/garnish/fuzzy/MatchResult.java` — Clone `positions` array in compact constructor to prevent mutable alias
3. [x] `garnish/src/main/java/dev/uilab/garnish/picker/FuzzyPicker.java` — Clamp `selection()` to `Math.max(0, ...)` to prevent negative index; add null guard on `toText.apply()` result in `computeFiltered`

## Wave 2 — Missing Test Coverage (depends on Wave 1 bugs being fixed)

4. [x] `garnish/src/test/java/dev/uilab/garnish/fuzzy/grammar/QueryParserTest.java` — Create with all operator cases: bare token, prefix/suffix/exact/negate operators, pipe OR, space AND, backslash escape, trailing pipe, double-negate, compound query
5. [x] `garnish/src/test/java/dev/uilab/garnish/fuzzy/grammar/GrammarMatcherTest.java` — Create covering all Term types: exact substring, prefix anchor, suffix anchor, negate rejects, OR group, AND groups require all, merged positions, unicode, empty query
6. [x] `garnish/src/test/java/dev/uilab/garnish/picker/PickerResultTest.java` — Create with: confirmed_isNotCancelled, cancelled_hasNoItems, confirmed_hasSelection_whenNonEmpty, first_returnsFirstItem, first_isEmpty_whenNoItems
7. [x] `garnish/src/test/java/dev/uilab/garnish/picker/FuzzyPickerTest.java` — Add tests: grammar enables query syntax, query seeds initial filter, header appears, noMatchText appears, pointer symbol, markers symbols, showCounter renders count

## Wave 3 — Documentation (independent of Wave 4, can parallelize)

8. [x] `LICENSE` — Add MIT license file at repo root (Copyright 2025 Antoine Neveux)
9. [x] `README.md` — Add root README.md with module table (garnish library, garnish-demo)
10. [x] `garnish/README.md` — Document grammar feature (config table row + query syntax subsection); all 15 missing config options (grammar, reverse, showCounter, header, noMatchText, pointer, markers, query, heightPercent, scrollbar, scrollbarThumbColor, preview, previewPosition, previewSize, previewTitle, previewBorder); missing CSS selectors (FuzzyPicker-prompt, FuzzyPicker-placeholder, FuzzyPicker-header, FuzzyPicker-counter); Tamboui SNAPSHOT note under Install

## Wave 4 — Build and Packaging (independent of Wave 3, can parallelize)

11. [x] `pom.xml` — Add `<url>`, `<licenses>`, `<developers>`, `<scm>` blocks; add `maven-source-plugin 3.3.1` and `maven-javadoc-plugin 3.11.2` to `<pluginManagement>`; remove dead `jline` entry from `<dependencyManagement>`; remove `parameters=true` from compiler config; add `<relativePath>` to child module parent declarations reminder
12. [x] `garnish/pom.xml` — Bind `maven-source-plugin` (`jar-no-fork`) and `maven-javadoc-plugin` (`jar`) executions; add `<relativePath>../pom.xml</relativePath>`
13. [x] `garnish-demo/pom.xml` — Add `<maven.deploy.skip>true</maven.deploy.skip>`; add `<relativePath>../pom.xml</relativePath>`; remove `-H:+UnlockExperimentalVMOptions` from native profile buildArgs
14. [x] `.github/workflows/ci.yml` — Create GitHub Actions CI: push/PR trigger, ubuntu-latest, Java 25 oracle distribution, `mvn -B verify -pl garnish -am`
15. [x] `garnish-demo/run.sh` — Fix hardcoded JAR name to use glob; fail loudly when `--native` but no GraalVM found

## Wave 5 — Minor Code Quality (depends on Wave 1)

16. [x] `garnish/src/main/java/dev/uilab/garnish/fuzzy/Scoring.java` — Refactor `bonusFor()` to use switch expression pattern (boundary check first, then camelCase); document `WHITE_CHARS` non-ASCII char (U+00A0) as intentional or remove
17. [x] `garnish/src/main/java/dev/uilab/garnish/fuzzy/grammar/GrammarMatcher.java` — Add comment anchoring `EXACT_MATCH_SCORE = 16` to `Scoring.SCORE_MATCH`; fix `fold()` already done in Wave 1 so this is the comment-only change
18. [ ] `garnish/src/main/java/dev/uilab/garnish/picker/FuzzyPicker.java` — Narrow `run()` / `runMulti()` / `runResult()` throws signature from `Exception` to `IOException` — SKIPPED: Tamboui API declares throws Exception; logged as Pending Decision

## Done When

- `mvn verify -pl garnish -am` exits 0 with all tests passing including new test classes
- `GrammarMatcher.fold()` uses `java.util.Locale.ROOT`
- `MatchResult` compact constructor calls `positions.clone()`
- `FuzzyPicker.selection()` wraps with `Math.max(0, ...)`
- `computeFiltered` skips null results from `toText.apply()`
- `QueryParserTest` exists with ≥12 test methods covering all operator cases
- `GrammarMatcherTest` exists with ≥9 test methods covering all Term types
- `PickerResultTest` exists with ≥5 test methods
- `FuzzyPickerTest` has ≥7 new test methods for config options
- `LICENSE` file exists at repo root with MIT text
- `README.md` exists at repo root with module table
- `garnish/README.md` includes grammar syntax table, all 27 config options documented, all CSS selectors documented
- `pom.xml` has `<licenses>`, `<developers>`, `<scm>` blocks and source+javadoc plugin management
- `garnish/pom.xml` binds source and javadoc jar goals
- `garnish-demo/pom.xml` has `maven.deploy.skip=true` and no `-H:+UnlockExperimentalVMOptions`
- `.github/workflows/ci.yml` exists and is syntactically valid YAML
- `run.sh` uses dynamic JAR glob and exits with error message when `--native` + no GraalVM

## Must Haves

- All bugs fixed as specified in RELEASE-PLAN.md §1 (exact signatures match)
- `mvn verify -pl garnish -am` must pass before any commit is finalized
- No test assertions modified by implement workers (TDD baseline must be respected)
- `fold()` fix uses `java.util.Locale.ROOT` — not `Locale.US` or other locale
- `MatchResult` must handle `positions == null` or `positions.length == 0` → `NO_POSITIONS`; else clone
- `run()` / `runMulti()` / `runResult()` signature change only valid if it compiles cleanly (IOException wraps terminal init)
- Documentation changes must not introduce factual errors about API behavior

## Notes
- ADR-001 (clean-room fzf port) is reinforced by Wave 1 Locale.ROOT fix — Unicode correctness is a stated principle
- Waves 3 and 4 can be executed in parallel (no shared files)
- Wave 5 task 17 (fold comment) is trivially small — can be merged with the Wave 1 GrammarMatcher commit
- RELEASE-PLAN.md §0 (tamboui SNAPSHOT → GA) is out of scope: external dependency, user must resolve manually
- `5.1 verify readline shortcuts`, `5.2 Ctrl+A select-all`, `5.3 mirror statics on Garnish`, `5.8 asciinema`: deferred (require manual testing or are feature additions beyond release prep)
