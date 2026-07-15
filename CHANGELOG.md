# Changelog

All notable changes to garnish are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project aims to follow
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.1.0] - 2026-06-29

### Added
- **FuzzyPicker** — inline fzf-style fuzzy selector for Tamboui.
- Clean-room port of fzf's v2 ranking algorithm with exact-order parity against
  `fzf --filter` 0.73.1 (graded boundary bonuses, consecutive-run rebasing).
- Code-point-correct matching (emoji and supplementary characters match and highlight
  correctly).
- Opt-in fzf query grammar: `'exact`, `^prefix`, `suffix$`, `!negate`, `|` (OR), space
  (AND), via a decorator matcher.
- Preview panes (`preview`, `previewPosition`, `previewSize`, `previewTitle`,
  `previewBorder`).
- Themes: `PickerTheme` record with `dracula`, `gruvbox`, `monochrome`, and `defaults`,
  plus CSS child selectors for every styleable part.
- Customization: `pointer`, `markers`, `header`, `showCounter`, `noMatchText`, `reverse`,
  `query` (initial), `scrollbar`.
- `PickerResult` typed return (`runResult`/`promptResult`) distinguishing cancellation
  from an empty selection and carrying the final query.
- GraalVM reachability metadata shipped in the library jar for downstream native builds.
- JaCoCo coverage gate on the matcher packages.

### Notes
- Targets Java 25.
- Maven Central publishing is prepared but deferred until the Tamboui dependency reaches a
  non-snapshot release.

[0.1.0]: https://github.com/aneveux/garnish/releases/tag/v0.1.0
