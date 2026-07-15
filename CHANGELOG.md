# Changelog

All notable changes to garnish are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project aims to follow
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Changed
- **Publishing model** — every commit on `master` is now published as an immutable
  incremental version (`0.3.0-rc<commitcount>.<sha>`) to a token-free static Maven repo on
  GitHub Pages, modelled on Jenkins Incrementals (`git-changelist-maven-extension` +
  `flatten-maven-plugin`). Replaces the GitHub Packages target, which required a token even
  to read. Only the latest 5 versions are retained.
- Tag pushes (`v*`) now only cut a GitHub Release; they no longer drive Maven publishing.

## [0.2.0] - 2026-07-15

### Added
- Multi-select with toggle-order preservation, preview panes, additional themes, and
  configurable icons/borders.

### Changed
- Extracted `PickerConfig`; simplified the public API surface.
- Renamed the package root and project identity to `me.neveux` / `garnish`.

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

[Unreleased]: https://github.com/aneveux/garnish/compare/v0.2.0...HEAD
[0.2.0]: https://github.com/aneveux/garnish/releases/tag/v0.2.0
[0.1.0]: https://github.com/aneveux/garnish/releases/tag/v0.1.0
