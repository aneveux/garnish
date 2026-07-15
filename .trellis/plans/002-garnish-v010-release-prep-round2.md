---
id: "002"
title: "garnish v0.1.0 Release Prep — Round 2"
status: in-progress
created: 2026-06-26
wave_count: 4
tdd_baseline_hash: c033117d486db1b839aa68f1dc640f20c8f0649d
tdd_commit_hash: 5ceacba47b412c681e5436774e6b64aed27f39ae
---

## Wave 1 — Critical Bug Fixes + Code Cleanup (parallel within wave)

Tasks a and c are independent. Task b touches FuzzyMatcher.java which GrammarMatcher.java
references — implement b (constant exposure) first within task a's commit.

1. [x] `garnish/src/main/java/dev/uilab/garnish/fuzzy/FuzzyMatcher.java` — §5.1: fix tiebreak in `rank()` to use `text.codePoints().count()` instead of `text.length()` (UTF-16 units wrong for emoji). §5.2: add `int SCORE_PER_CHAR = 16;` interface constant with brief Javadoc.
2. [ ] `garnish/src/main/java/dev/uilab/garnish/fuzzy/grammar/GrammarMatcher.java` — §1.1: replace `isMixedCase(pattern)` in `fold()` with `caseMode.isCaseSensitive(pattern)` to align with CaseMode contract. §1.2: fix `exact()`, `prefix()`, and `suffix()` to compute `codePointCount` on the folded string (not the original), then map positions from the folded string's code-point space. §5.2: replace the magic literal `EXACT_MATCH_SCORE = 16` with `FuzzyMatcher.SCORE_PER_CHAR`, and drop the now-redundant constant field. (Depends on task 1 exposing SCORE_PER_CHAR — do task 1 first.)
3. [x] `garnish/src/main/java/dev/uilab/garnish/fuzzy/grammar/QueryParser.java` — §1.3: replace `body.endsWith("\\$")` with a `countTrailingBackslashes` helper that counts backslashes before the final `$`; odd count = escaped (suppress suffix), even count = `$` is real suffix anchor.

## Wave 2 — Test Additions (depends on Wave 1 being complete)

These tasks are independent file additions/extensions — they can run in parallel.

4. [ ] `garnish/src/test/java/dev/uilab/garnish/fuzzy/ScoringTest.java` — §4.1: create with 9 test methods: `charClass_classifiesDelimiterChars`, `charClass_classifiesNonAsciiWhitespace` (U+2003 em-space → CHAR_WHITE), `charClass_classifiesNonAsciiLetters` (ü/Ü → CHAR_LOWER/CHAR_UPPER), `charClass_classifiesNonAsciiDigit` (Arabic-Indic ٠ → CHAR_DIGIT), `bonusFor_delimiterToWordChar_givesBoundaryDelimiterBonus`, `bonusFor_lowerToDigit_givesCamelBonus`, `bonusFor_upperToDigit_givesCamelBonus`, `bonusFor_whiteToUpper_givesBoundaryWhiteBonus`, `bonusFor_digitToLower_givesZero`.
5. [ ] `garnish/src/test/java/dev/uilab/garnish/fuzzy/CaseModeTest.java` — §4.2: create with 6 test methods: `smart_isInsensitive_whenAllLowercase`, `smart_isSensitive_whenAnyUppercase` (test "Foo", "FOO", "fOO"), `smart_isSensitive_withNonLatinUppercase` ("Ü" or "Ñ"), `sensitive_alwaysTrue`, `insensitive_alwaysFalse`, `smart_emptyQuery_isInsensitive`.
6. [ ] `garnish/src/test/java/dev/uilab/garnish/picker/GarnishTest.java` — §4.3: create with 2 test methods: `fuzzyPicker_withToText_returnsNonNull`, `fuzzyPicker_strings_returnsNonNull`.
7. [ ] `garnish/src/test/java/dev/uilab/garnish/fuzzy/grammar/GrammarMatcherTest.java` — §4.4/4.5/4.6: add 6 test methods: `exactTerm_isCaseSensitive_whenSensitiveMode` (`'Check` must NOT match `checkout` with SENSITIVE), `exactTerm_isInsensitive_whenInsensitiveMode` (`'CHECK` MUST match `checkout`), `prefixTerm_respectsCaseSensitiveMode`, `suffixTerm_respectsInsensitiveMode`, `positions_deduped_whenAndGroupsOverlap` (`"'it ^git"` against `"git"` → [0,1,2] not duped), `negatePrefix_excludesCandidatesStartingWithPrefix` (`"!^git"` matches `"not git"` but not `"git checkout"`).
8. [ ] `garnish/src/test/java/dev/uilab/garnish/fuzzy/grammar/QueryParserTest.java` — §4.7: add 2 test methods: `parse_escapedDollar_preventsBeingSuffix` (token `foo\$` → Fuzzy term, pattern `foo$`), `parse_doubleBackslashThenDollar_isSuffix` (token `foo\\$` → Suffix term, pattern `foo\`).
9. [ ] `garnish/src/test/java/dev/uilab/garnish/fuzzy/FzfV2MatcherTest.java` — §4.8: add 1 test method: `singleCharQuery_prefersWordBoundaryPosition` — verify that `match("a", "x_abc")` returns positions `[2]` (after `_`) not `[1]`. §4.10: add 1 test method: `rank_tiebreakByLength_usesCodePointCount` — candidates `"ab😀"` (emoji, 3 code points, length 4) and `"abc"` (3 code points, length 3) with equal scores → `"abc"` ranks first.
10. [ ] `garnish/src/test/java/dev/uilab/garnish/picker/FuzzyPickerTest.java` — §4.9: add 1 test method: `previewBottom_rendersPreviewBelowList` — use `renderToText(80, 20)` with a BOTTOM preview, pick "cherry", check output contains `"PREVIEW:cherry"`.
11. [ ] `garnish/src/test/resources/fuzzy/corpus.txt` + `garnish/src/test/resources/fuzzy/expected.txt` — §4.11: expand corpus to 50+ candidates including: long paths (`src/main/java/com/example/MyService.java`), camelCase with digits (`getUserByEmailV2`, `MyClass123`), repeated chars (`aaardvark`, `Mississippi`), non-ASCII path. Add expected entries for new queries: `v2`, `src/main`, one uppercase query. Regenerate expected.txt entries from the documented fzf command (or derive them logically per the algorithm, matching fzf v0.73.1).

## Wave 3a — CI/CD and Build Hygiene (independent of Wave 2, can run in parallel with Wave 3b)

12. [ ] `.github/workflows/release.yml` — §2.1: change both `release` and `pages` jobs from `distribution: temurin` to `distribution: oracle` for JDK 25. §2.2: fix Pages job `path: garnish/target/reports/apidocs` → `path: garnish/target/site/apidocs`.
13. [ ] `.github/workflows/build.yml` — §2.3: delete this file (the `ci.yml` file is the targeted one; `build.yml` is redundant and creates duplicate status checks on every push/PR).
14. [ ] `.github/workflows/ci.yml` — §2.4: already uses `oracle`; no change needed for distribution. §2.5: add a javadoc validation step: append `run: mvn -B -pl garnish -am javadoc:javadoc -q -DskipTests` as a separate step after the verify step.
15. [ ] `pom.xml` — §5.4: remove `<dependency>` for `mockito-core` from `<dependencyManagement>` and remove `<mockito.version>` property. §5.5: remove `<jline.version>` property (declared but never referenced by any `<dependency>`). §6.1: add `maven-enforcer-plugin 3.5.0` to `<build><plugins>` (not just pluginManagement) with requireMavenVersion `[3.9,)` and requireJavaVersion `[25,)`. §6.3: add `<project.build.outputTimestamp>2025-01-01T00:00:00Z</project.build.outputTimestamp>` to `<properties>`.
16. [ ] `garnish/pom.xml` — §5.4: remove `<dependency>` for `mockito-core` (it is declared in garnish/pom.xml test scope but never imported). §6.2: keep the existing source/javadoc plugin execution in garnish/pom.xml as-is; remove the duplicate source/javadoc executions from the `<release>` profile in `pom.xml` (root level) since garnish/pom.xml already attaches them unconditionally.

## Wave 3b — Documentation (independent of Wave 2, can run in parallel with Wave 3a)

17. [ ] `garnish/README.md` — §3.3: the grammar table appears twice (lines 99–112 "Query grammar" section under Features, and lines 113–126 standalone "## Query grammar" section). Remove the inline one under "### Query grammar" inside "## Features" (lines 99–112) and replace it with a one-line link to the standalone section. §3.4: CSS selector table lists `ListElement-item:selected` for the highlighted row; FuzzyPicker.java Javadoc at class level (line 81) says `FuzzyPicker-item:selected`. Update the README table entry to `FuzzyPicker-item:selected`. §3.6: the `scrollbarThumbColor(Color)` method exists in FuzzyPicker source but is absent from the config table — add it between `scrollbar` and `preview` rows.

## Done When

- `mvn verify -pl garnish -am` exits 0 with all tests passing
- `GrammarMatcher.fold()` uses `caseMode.isCaseSensitive(pattern)` (not `isMixedCase`)
- `GrammarMatcher.exact()`, `prefix()`, `suffix()` compute `codePointCount` on the folded string
- `QueryParser.toBareTerm()` uses a trailing-backslash counter to determine if `$` is a suffix anchor
- `FuzzyMatcher` interface declares `int SCORE_PER_CHAR = 16`
- `FuzzyMatcher.rank()` tiebreak uses `text.codePoints().count()` not `text.length()`
- `GrammarMatcher` references `FuzzyMatcher.SCORE_PER_CHAR` (no standalone `EXACT_MATCH_SCORE = 16` literal)
- `ScoringTest` exists with 9 test methods, all passing
- `CaseModeTest` exists with 6 test methods, all passing
- `GarnishTest` exists with 2 test methods, all passing
- `GrammarMatcherTest` has 6 new test methods (§4.4/4.5/4.6)
- `QueryParserTest` has 2 new test methods (§4.7) including the double-backslash suffix test passing
- `FzfV2MatcherTest` has 2 new test methods (§4.8 single-char boundary, §4.10 emoji tiebreak)
- `FuzzyPickerTest` has 1 new test method (§4.9 BOTTOM preview)
- `corpus.txt` has 50+ entries
- `expected.txt` has queries: `gco`, `config`, `fzf`, `git`, `fbb`, `app`, `java`, `v2`, `src/main`, plus at least one uppercase query
- `.github/workflows/release.yml` uses `distribution: oracle` in both jobs
- `.github/workflows/release.yml` Pages job uses `path: garnish/target/site/apidocs`
- `.github/workflows/build.yml` is deleted
- `.github/workflows/ci.yml` has a javadoc validation step
- `pom.xml` has no `<mockito.version>` property and no `mockito-core` dependencyManagement entry
- `pom.xml` has no `<jline.version>` property
- `pom.xml` has `maven-enforcer-plugin` execution in `<build><plugins>` enforcing Maven 3.9+ and Java 25+
- `pom.xml` has `<project.build.outputTimestamp>` in properties
- Release profile in `pom.xml` has no duplicate source/javadoc executions
- `garnish/pom.xml` has no mockito-core dependency
- `garnish/README.md` has no duplicate grammar section (Features section links to the standalone grammar section)
- `garnish/README.md` CSS selector table shows `FuzzyPicker-item:selected` (not `ListElement-item:selected`)
- `garnish/README.md` config table includes `scrollbarThumbColor(Color)` row

## Must Haves

- `mvn verify -pl garnish -am` must pass before any commit is merged
- GrammarMatcherLocaleTest must pass (or be updated to test the correct behavior after §1.1 fix — if the fix makes `"'INSTALL"` case-sensitive, the locale test assertion must be adjusted; log this as a Pending Decision)
- No test assertions removed — only added or corrected when they test the wrong behavior (bugs)
- §5.4 pom cleanup must not break the build (mockito is declared but unused; verify no test actually imports it before removing)
- §6.2 removal of duplicate plugin binding from release profile must not affect `mvn -Prelease -pl garnish deploy` (the garnish/pom.xml binding remains, so sources/javadoc are still attached)
- §4.11 golden corpus: new queries must be validated against fzf v0.73.1 output or documented as "algorithm-derived"; do NOT invent expected orderings
- §2.3 deleting build.yml: verify build.yml has no unique steps that ci.yml lacks; if it does, migrate them before deleting

## Notes

- Stewardship: §1.1 fix aligns with Vision principle 1 (fidelity to fzf) and principle 3 (Unicode correctness). Current isMixedCase logic diverges from fzf's actual smart-case behavior.
- Stewardship: §1.2 is a preventive Unicode correctness fix per Vision principle 3.
- §5.3 (throws IOException narrowing) remains a Pending Decision: blocked by Tamboui API declaring `throws Exception`. Not included in this plan.
- §3.1 (terminal recording/gif) and §3.2 (root README badges) are not in this plan: require manual recording and are adoption-oriented, not release blockers.
- §7.x feature gaps (Ctrl+A multi-select, PreviewPosition.LEFT/TOP) are not in this plan: feature additions, post-release scope.
