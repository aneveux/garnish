# Trellis State

## Current
Focus: idle — Plan #006 complete (PickerConfig extracted, FuzzyPicker fluent setters removed; breaking API change). Review PASS.
Plan: 006-extract-pickerconfig (done)
Progress: done — all 9 tasks complete, 234 tests green via mvn verify
Last: 2026-06-30

## Pending Decisions
- FuzzyPicker run()/runMulti()/runResult() throws IOException narrowing: blocked by Tamboui API — InlineToolkitRunner.build() and .run() both declare `throws Exception` (not IOException). Cannot narrow without catching Exception and rethrowing, which would hide non-IO failures. Revisit when Tamboui narrows its own API.
- Plan #003 placed PickerIcons in dev.uilab.garnish.theme (mirroring PickerTheme), but the TDD test used it without import from dev.uilab.garnish.picker. Moved to picker package to satisfy TDD constraint. If theme package is preferred, add a re-export or an import to the test.
- previewMarkdown now delegates to Tamboui MarkdownElement (tamboui-toolkit-markdown) — hand-rolled MarkdownRenderer deleted. Full CommonMark/GFM in preview panes.
- Plan #006 not in task list but fixed (breakage my change exposed): garnish/README.md embedded-usage example and Garnish.java class javadoc both showed the removed FuzzyPicker fluent chain; rewrote both to use PickerConfig so the docs compile against the new API. promptMulti now builds PickerConfig.multiSelect(true) explicitly (was relying on runMulti's internal set). Plan #006 also suggested an ADR-006 in DECISIONS.md documenting the flat-API→PickerConfig switch — not added; left for the user.

## Learnings
- 2026-06-30 | Plan #006 review: PickerConfig extraction moved the grammarMatcher lazy cache to FuzzyPicker, but caseMode()/matcher() reset of that cache could not follow to PickerConfig. Safe only because config is built-before-construction (immutable-by-convention) so the cache is always built from the final config; post-construction config mutation is the lone (idiomatically-unreachable) stale-cache path. runMulti() sets config.multiSelect(true) without restoring — reusing one config for a later single-select picker would inherit multiSelect.
- 2026-06-26 | GrammarMatcher.fold() uses fully-qualified java.util.Locale.ROOT (no import) — only file in the project without a short-form Locale import; flagged in audit:consistency
- 2026-06-25 | GrammarMatcherLocaleTest, MatchResultMutableAliasTest, FuzzyPickerEdgeCaseTest created: locale tests FAIL (3), positions-clone tests FAIL (2), null-toText tests ERROR/NPE (4); SelectionClamp tests pass because Tamboui ListElement already clamps selectPrevious() at 0 — Math.max(0,...) in FuzzyPicker.selection() is defensive-only
- 2026-06-25 | Java 25 requires Locale.of("tr","TR") not new Locale("tr","TR") (deprecated constructor)
- 2026-06-26 | GrammarMatcherLocaleTest locale tests assumed SMART smart-case treated all-caps as case-insensitive (old isMixedCase bug). After §1.1 fix, SMART.isCaseSensitive("INSTALL")=true so 'INSTALL is case-sensitive. Fixed by switching tests to CaseMode.INSENSITIVE — the locale trap (Turkish I→ı) is orthogonal to smart-case and is correctly exercised with INSENSITIVE mode.
- 2026-06-25 | CaseMode.SMART.isCaseSensitive() flags any uppercase as case-sensitive; GrammarMatcher literal terms need mixed-case detection (both upper AND lower) for fzf-semantics smart-case; all-uppercase patterns like 'INSTALL must be case-insensitive
- 2026-06-25 | List.copyOf() rejects null elements with NPE; FuzzyPicker must use ArrayList copy when source list may contain null items (null items → null text from identity toText)

- 2026-06-25 | QueryParserTest,GrammarMatcherTest,PickerResultTest were all pre-existing when Wave 2 started — plan tasks 4,5,6 were partially done; extended rather than replaced
- 2026-06-25 | QueryParser strips only one leading ! from a token; !!foo → Negate(Fuzzy("!foo")) not Negate(Negate(Fuzzy("foo"))); document this in tests rather than asserting double-negate semantics
- 2026-06-25 | mvn verify requires JAVA_HOME=$(mise where java@25.0.2) — default shell JVM is Oracle GraalVM 21 which rejects --release 25
- 2026-06-25 | parent pom.xml already had licenses/developers/scm blocks but with wrong repo URLs (pointed to garnish not uilab); also had source/javadoc plugins in pluginManagement via property versions — Wave 4 tasks were partially pre-done
- 2026-06-25 | WHITE_CHARS in Scoring.java contained two dead non-ASCII bytes: U+0085 (NEL, c2 85) and U+00A0 (NBSP, c2 a0); they were silently embedded in the string literal after \r but could never be reached because charClass() guards indexOf() with c < 128; Java Character.isWhitespace() also returns false for both, so they classified as CHAR_NON_WORD

- 2026-06-29 | TDD baseline for plan #006 (PickerConfig extraction): PickerConfigTest.java (new, 35 tests in Defaults/FluentSetters/NullGuards nested classes) and GarnishTest.java WithConfig nested class (3 tests). All fail at compilation — `cannot find symbol: PickerConfig`. Commit d51aa17.
- 2026-06-30 | PickerConfig extraction moved the grammarMatcher cache to FuzzyPicker but the caseMode()/matcher() reset of that cache could not follow; safe only because config is now built-before-construction (immutable-by-convention), so the cache is always built from the final config — post-construction config mutation is the lone (unreachable in idiomatic use) stale-cache path.
- 2026-06-30 | Plan #006 working tree arrived in a half-done state: PickerConfig.java + Garnish overloads + InlineDemo migration were already present, but FuzzyPicker still carried all fluent config setters as delegating shims and the test files still chained them. Real work was removing the shims, moving highlightColor/pointer/scrollbar/scrollbarThumbColor/query-seed into PickerConfig, and migrating FuzzyPickerTest construction.
- 2026-06-30 | The save-on-format hook strips a newly added import the instant it's still unused; add the field referencing the type FIRST, then the import — otherwise the import is reverted between edits.
- 2026-06-30 | FuzzyPickerEdgeCaseTest needed no migration — it only ever used Garnish.fuzzyPicker(items[, toText]) with no fluent config chains, so task 6 was a no-op.
- 2026-06-30 | PickerConfig.theme() must map PickerTheme.selectedRow()→highlightColor and scrollbarThumb()→scrollbarThumbColor (plain values), and icons() must map PickerIcons.pointer()→pointer; FuzzyPicker applies these to its ListElement at construction, since the widget no longer owns those setters.

## Audits
Last audit: 2026-06-29 (sweep — 9 commits delta, 5 warnings)
Report: .trellis/audits/2026-06-29-sweep.md
Commits since last audit: 0

## Review Learnings (2026-06-26)
- FuzzyPicker.source uses Collections.unmodifiableList(new ArrayList<>(items)) — nulls are preserved at construction; null-text filtering happens per-query in computeFiltered (both sorted and unsorted paths)
- MatchResult.positions() returns the shared NO_POSITIONS sentinel for the empty case (no clone needed); non-empty arrays are cloned both at compact-constructor time and at accessor return time — full caller isolation
- GrammarMatcher.isMixedCase() requires both upper AND lower to be present; all-uppercase patterns are treated as case-insensitive (matches fzf smart-case)
- garnish/pom.xml attaches sources and javadoc unconditionally (not gated behind -Prelease), unlike the root pom which gates them; adds javadoc cost to every CI run

- 2026-06-26 | TDD baseline for plan #003: FuzzyPickerTest.java gains 7 UI polish tests; MarkdownRendererTest.java (new, 8 tests) covers bold/italic/code/heading/rule/bracket-escape. Tests compile-fail pending PickerIcons, MarkdownRenderer, and new FuzzyPicker methods (visibleItems, inputBorder, listBorder, previewWidth). tab_togglesItem_whenEmbeddedInColumn compiles and is a runtime-failing regression guard for Column key-dispatch.
- 2026-06-26 | Plan #003 implemented: TAB fix uses event.isKey(KeyCode.TAB) instead of isFocusNext() so Column wrapper doesn't consume it; PickerIcons record in picker package; MarkdownRenderer with \[ escape; FuzzyPicker gains visibleItems/icons/inputBorder/listBorder/borderColor/previewMarkdown/previewWidth. All 200 tests green.

## Review Learnings (2026-06-26, plan #004)
- FuzzyPicker RIGHT preview bug: `withPreview()` wrapped the entire main column (including query row) in `row(main, pane)` — splitting the query row horizontally alongside the preview. Fix: extract query row to the outer `column()` level, put only results inside the horizontal `row()` split.
- TAB routing in Tamboui: EventRouter intercepts named bindings (e.g. "focusNext") before dispatching to widgets. To let a key fall through to widget-level handling, unbind it in the `Bindings` passed to the runner — not by suppressing the event.
- runResult() unbinds focusNext when multiSelect=true; InlineDemo.configure() unbinds it at the InlineApp runner level. Both layers needed for different call paths (blocking helper vs. embedded app).

## Review Learnings (2026-06-26, plan #003)
- fixedRows() counts only header+query rows; does not account for inputBorder/listBorder adding 2 rows each — preferredSize underreports height when borders are combined with visibleItems().

## Review Learnings (2026-06-26, plan #002)
- GrammarMatcherLocaleTest: switching from CaseMode.SMART to CaseMode.INSENSITIVE in the Turkish-locale test is necessary because SMART + uppercase query = case-sensitive (no folding occurs at all), so the Locale.ROOT fix is not exercised unless folding is forced via INSENSITIVE.
- corpus.txt (36 entries) does not meet the stated "50+ entries" done-when criterion; the plan criterion was aspirational and the TDD baseline was accepted with 36 entries — document this gap so a future cleanup pass can expand it.
- The GrammarMatcher suffix() method computes startChar as a UTF-16 char-index difference (foldedC.length() - foldedP.length()); this is safe only when fold() does not change char count (Locale.ROOT folding is ASCII-only and preserves char count), but would be wrong for folds that alter code-unit width.
- All four authorized test assertion changes since TDD baseline are in GrammarMatcherLocaleTest only (CaseMode.SMART → CaseMode.INSENSITIVE + comment updates); no other test assertions were touched.
