# garnish

A personal component library for [Tamboui](https://github.com/tamboui/tamboui), the Java TUI
framework. garnish holds the terminal UI components I reuse across CLI projects.

> **Status:** every commit on `master` is published as an immutable version to a
> token-free Maven repo on GitHub Pages.

## Requirements

- Java 25+
- Tamboui 0.4.x (the library depends on `tamboui-toolkit` only)

## Install

garnish depends only on `tamboui-toolkit`. You pick a terminal backend in your own
application (the demo uses `tamboui-jline3-backend`).

garnish is published to a static Maven repository on GitHub Pages — **no token required**.
Add the repository, then pin an exact version. Every commit on `master` produces a unique,
immutable version like `0.3.0-rc474.9577fe6b8ea6`; browse the current list at
[maven-metadata.xml](https://aneveux.github.io/garnish/me/neveux/garnish/maven-metadata.xml).

```xml
<repositories>
  <repository>
    <id>garnish-gh-pages</id>
    <url>https://aneveux.github.io/garnish/</url>
    <releases><enabled>true</enabled></releases>
    <snapshots><enabled>false</enabled></snapshots>
  </repository>
</repositories>

<dependency>
  <groupId>me.neveux</groupId>
  <artifactId>garnish</artifactId>
  <version>0.3.0-rc474.9577fe6b8ea6</version> <!-- pick a current version from the repo -->
</dependency>
```

> Only the **latest 5** versions are retained, so treat a pinned version as short-lived —
> bump to a current one when you update. Versions are immutable: a given version always
> maps to the exact commit it was built from.

## Quick start

The blocking one-liner runs the picker inline and returns the choice:

```java
Optional<String> picked = FuzzyPicker.prompt(commands, Function.identity());
picked.ifPresent(System.out::println);
```

Multi-select returns every toggled item:

```java
List<String> picked = FuzzyPicker.promptMulti(branches, Branch::name);
```

Need to tell "cancelled" apart from "selected nothing"? Use the typed result:

```java
PickerResult<Branch> result = FuzzyPicker.promptResult(branches, Branch::name);
if (result.isCancelled()) return;
result.first().ifPresent(this::checkout);
```

## Embedding in a Tamboui app

`FuzzyPicker` is a Tamboui element, so it composes into any layout and is driven by an
`InlineToolkitRunner` (or `InlineApp`). The blocking helpers above are built on exactly
this:

```java
var config = PickerConfig.<String>defaults()
    .prompt("❯ ")
    .placeholder("Fuzzy-find a command…")
    .height(12)
    .theme(PickerTheme.dracula())
    .preview(cmd -> describe(cmd))
    .onSelect(this::run)
    .onCancel(this::quit);
var picker = Garnish.fuzzyPicker(commands, config);

runner.run(() -> column(text("Commands").bold(), picker));
```

## Features

### fzf v2 ranking

The matcher is a clean-room port of fzf's `FuzzyMatchV2`: a Smith-Waterman dynamic
program with affine gaps, graded word-boundary bonuses (whitespace > delimiter > other),
camelCase humps, and consecutive-run rebasing. It ranks a frozen corpus identically to
`fzf --filter` 0.73.1. It exposes both the score and the matched character positions,
which drive highlighting. See [docs/algorithm.md](docs/algorithm.md).

### Query grammar

See [Query grammar](#query-grammar) below for the full syntax reference.

## Query grammar

Pass `.grammar(true)` to enable fzf's query syntax. Terms are space-separated AND;
`|` joins OR alternatives.

| Syntax | Meaning |
|---|---|
| `foo` | fuzzy match |
| `'exact` | substring match |
| `^prefix` | anchored to start |
| `suffix$` | anchored to end |
| `!negate` | exclude matches |
| `a \| b` | match a OR b |

### Preview pane

```java
config.preview(item -> renderPreview(item))   // Function<T, String>
      .previewPosition(PreviewPosition.RIGHT)  // RIGHT, BOTTOM, or NONE
      .previewSize(Constraint.percentage(50))
      .previewTitle("Preview");
```

### Themes

Built-in themes: `PickerTheme.dracula()`, `gruvbox()`, `catppuccinLatte()`,
`catppuccinFrappe()`, `catppuccinMacchiato()`, `catppuccinMocha()`, `monochrome()`, `defaults()`.
Derive your own with `withMatch(...)` / `withSelectedRow(...)`. Theme fields left null fall
through to CSS and then the built-in defaults.

```java
config.theme(PickerTheme.gruvbox().withMatch(Style.EMPTY.fg(Color.PINK)));
```

### Icons

`PickerIcons` is a record with `pointer`, `selectedMarker`, and `unselectedMarker` fields.
Null fields keep the current value. Factory methods:

| Factory | pointer | selectedMarker | unselectedMarker |
|---|---|---|---|
| `PickerIcons.defaults()` | `"▶ "` | `"◉ "` | `"○ "` |
| `PickerIcons.minimal()` | `"  "` | `"* "` | `"  "` |
| `PickerIcons.nerd()` | Nerd Font glyph | Nerd Font glyph | Nerd Font glyph |

```java
config.icons(PickerIcons.minimal());
```

## Keys

| Key | Action |
|---|---|
| type | filter |
| ↑ / ↓ | move selection |
| PgUp / PgDn | move by a page |
| Tab | toggle item (multi-select) |
| Enter | confirm |
| Esc | cancel |

## Configuration

| Method | Default | Purpose |
|---|---|---|
| `prompt(String)` | `"> "` | text before the query |
| `placeholder(String)` | `""` | hint shown when the query is empty |
| `header(String)` | `""` | header line above the query |
| `height(int)` | `10` | initial inline height (grows as needed) |
| `pointer(String)` | `"▶ "` | selected-row pointer symbol |
| `markers(String, String)` | `"◉ "`, `"○ "` | multi-select toggle markers |
| `showCounter(boolean)` | `false` | show a `matched/total` counter |
| `noMatchText(String)` | `"no matches"` | message when nothing matches |
| `reverse(boolean)` | `false` | render the list above the query |
| `query(String)` | `""` | seed an initial query |
| `highlightColor(Color)` | cyan | color of the selected row |
| `matchStyle(Style)` | bold yellow | style of matched characters |
| `theme(PickerTheme)` | — | apply a bundled theme |
| `caseMode(CaseMode)` | `SMART` | `SMART` / `SENSITIVE` / `INSENSITIVE` |
| `matcher(FuzzyMatcher)` | fzf v2 | swap the ranking algorithm |
| `grammar(boolean)` | `false` | enable the fzf query grammar |
| `sort(boolean)` | `true` | `false` filters only, keeping input order |
| `multiSelect(boolean)` | `false` | Tab toggles, `onSelectMany` returns the set |
| `scrollbar(ScrollBarPolicy)` | as needed | result-list scrollbar policy |
| `scrollbarThumbColor(Color)` | — | scrollbar thumb color |
| `icons(PickerIcons)` | — | apply an icon preset; null fields keep current value |
| `visibleItems(int)` | — | set the number of visible list rows; `preferredSize` returns `n + fixedRows()` |
| `inputBorder(boolean)` | `false` | wrap the query row in a rounded border |
| `listBorder(boolean)` | `false` | wrap the results list in a rounded border |
| `borderColor(Color)` | `null` | color applied to both the input and list borders |
| `preview(Function<T,String>)` | — | preview pane for the highlighted item |
| `previewPosition(PreviewPosition)` | `RIGHT` | where the preview pane sits (`RIGHT`, `BOTTOM`, `NONE`) |
| `previewSize(Constraint)` | 50% | size of the preview pane split |
| `previewWidth(int)` | — | shortcut for `previewSize(Constraint.percentage(n))` |
| `previewTitle(String)` | `""` | title shown above the preview pane |
| `previewBorder(boolean)` | `true` | show border around the preview pane |
| `previewMarkdown(boolean)` | `false` | render preview content as CommonMark/GFM via Tamboui's `MarkdownElement` |
| `onSelect(Consumer<T>)` | (none) | called with the chosen item |
| `onSelectMany(Consumer<List<T>>)` | (none) | called with the toggled set |
| `onCancel(Runnable)` | (none) | called on Esc |

## Styling with CSS

Every styleable part is exposed as a CSS child selector, so a host app's stylesheet can
theme the picker:

| Selector | Targets |
|---|---|
| `FuzzyPicker` | the container |
| `FuzzyPicker-prompt` | the prompt |
| `FuzzyPicker-placeholder` | the placeholder |
| `FuzzyPicker-match` | matched characters within a row |
| `FuzzyPicker-header` | the header line |
| `FuzzyPicker-counter` | the result counter |
| `FuzzyPicker-item:selected` | the highlighted row |

```css
FuzzyPicker-match { color: green; text-style: bold; }
```

A programmatic `matchStyle(...)` (or a non-null `PickerTheme` field) overrides CSS. Leave
it unset to let CSS apply.

## Demo

```sh
./garnish-demo/run.sh            # JVM
./garnish-demo/run.sh --native   # GraalVM native image (needs GraalVM for JDK 25)
```

## Native image

The library ships its GraalVM reachability metadata under
`META-INF/native-image/me.neveux/garnish/`, so downstream consumers building a native
image get Tamboui's key bindings working without extra configuration. The picker itself
adds no reflection: the matcher is pure arithmetic and the component is plain Tamboui
elements.

## Releasing

Publishing is fully automatic and modelled on [Jenkins Incrementals](https://www.jenkins.io/doc/developer/publishing/incrementals/).
Every push to `master` triggers `.github/workflows/incrementals.yml`, which builds, tests,
and deploys an immutable version to the `gh-pages` branch (served as a static Maven repo).

- **Version scheme:** `${revision}${changelist}`. A local build resolves to
  `0.3.0-SNAPSHOT`. CI passes `-Dset.changelist` and the
  [`git-changelist-maven-extension`](https://github.com/jenkins-infra/incrementals-tools)
  (in `.mvn/`) rewrites `changelist` to `-rc<commitcount>.<sha>` — one unique version per
  commit. `flatten-maven-plugin` bakes the resolved version into the deployed POMs.
- **Reproduce a versioned build locally** (clean tree required — the extension refuses to
  run on uncommitted changes):

  ```sh
  mvn -Dset.changelist -DskipTests clean install
  ```
- **Retention:** `.github/scripts/prune-maven-repo.py` keeps the newest 5 versions and
  regenerates `maven-metadata.xml`, bounding the Pages site.
- **Tags** (`v*`) are human milestone markers: `release.yml` cuts a GitHub Release with
  auto-generated notes, the matching jars, and a link to the update site plus the consumer
  snippet for that version. They don't drive Maven publishing — the tagged commit was already
  published when it landed on `master`.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). The fzf algorithm port is **clean-room** — derived
from the documented algorithm and constants, never copied from fzf's source.

## License

[MIT](../LICENSE).
