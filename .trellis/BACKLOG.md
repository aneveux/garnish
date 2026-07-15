# Backlog

## Open

### Critical

### Warning
- [ ] garnish/pom.xml attaches sources/javadoc unconditionally (not gated behind -Prelease) — adds javadoc cost to every CI run — `user` 2026-06-26
- [ ] corpus.txt has 51 entries; consider expanding further with non-ASCII paths and camelCase+digit combos, then revalidate against real fzf binary — `review:002` 2026-06-26
- [x] MarkdownRenderer uses undocumented `\[` escape — replaced by Tamboui `MarkdownElement` — `audit:consistency` done 2026-06-29
- [ ] pom.xml SNAPSHOT dependency (tamboui 0.4.0-SNAPSHOT) in released v0.1.0 — hard blocker for Maven Central — `audit:consistency` 2026-06-29
- [ ] ARCHITECTURE.md layer 3 missing PickerIcons and MarkdownRenderer (added in plans 002/003) — `audit:architecture` 2026-06-29
- [ ] fixedRows() doesn't account for combined inputBorder + listBorder + visibleItems() — preferredSize underreports height — `audit:architecture` 2026-06-29

### Normal
- [x] FuzzyPicker: extract config fields (prompt, placeholder, height, sort, multiSelect, etc.) into a separate PickerConfig class — large refactor with API implications — `review:local` done 2026-06-30 (plan #006)
- [ ] Record terminal gif (vhs or asciinema) showing filtering, preview, multi-select, theme — embed in root README and garnish/README.md — `release-plan` 2026-06-29
- [ ] Update install coordinates in garnish/README.md for v0.1.0 (GitHub Releases, local mvn install from source) — `release-plan` 2026-06-29
- [ ] Add Ctrl+A (select all) / Ctrl+D (deselect all) for multi-select mode — `release-plan` 2026-06-29
- [ ] Verify readline shortcuts in demo: Ctrl+W, Ctrl+U, Ctrl+K, Ctrl+A, Ctrl+E — `release-plan` 2026-06-29
- [ ] CI consolidation: build.yml (temurin, full reactor) vs ci.yml (oracle, -pl garnish -am) — keep both or merge? — `user` 2026-06-26
- [ ] FuzzyPicker run()/runMulti()/runResult(): narrow `throws Exception` → `throws IOException` when Tamboui narrows InlineToolkitRunner API — `user` 2026-06-26
- [ ] LICENSE year: "2026" — should it be "2025-2026" if project was active in 2025? — `user` 2026-06-26

## Done
- [x] GrammarMatcher.java:136 — add `import java.util.Locale` — `audit:consistency` done 2026-06-26
- [x] FuzzyPickerTest.java — retire stale "FAILS until" / "compile-fails" comments — `audit:debt` done 2026-06-26
- [x] Fix GrammarMatcher.fold() Locale.ROOT — `user` done 2026-06-26
- [x] Fix MatchResult compact constructor array clone — `user` done 2026-06-26
- [x] Fix FuzzyPicker selection() clamp + null toText guard — `user` done 2026-06-26
- [x] Add QueryParserTest, GrammarMatcherTest — `user` done 2026-06-26
- [x] Add PickerResultTest, extend FuzzyPickerTest — `user` done 2026-06-26
- [x] Add LICENSE file — `user` done 2026-06-26
- [x] Add root README.md — `user` done 2026-06-26
- [x] Document grammar feature + all config options + CSS selectors in garnish/README.md — `user` done 2026-06-26
- [x] Add POM publishing metadata (licenses, developers, scm) — `user` done 2026-06-26
- [x] Add maven-source-plugin + maven-javadoc-plugin — `user` done 2026-06-26
- [x] Add maven.deploy.skip to garnish-demo — `user` done 2026-06-26
- [x] Add GitHub Actions CI — `user` done 2026-06-26
- [x] Fix run.sh JAR name + GraalVM fail-loud — `user` done 2026-06-26
- [x] Refactor Scoring.bonusFor() switch expression — `user` done 2026-06-26
- [x] Remove dead WHITE_CHARS non-ASCII bytes — `user` done 2026-06-26
- [x] Anchor EXACT_MATCH_SCORE comment in GrammarMatcher — `user` done 2026-06-26
