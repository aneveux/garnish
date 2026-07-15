# garnish

A component library for [Tamboui](https://github.com/tamboui/tamboui), the Java TUI
framework. garnish holds the terminal UI components I reuse across CLI projects — the
gum-for-Java idea, built on Tamboui's toolkit.

The first component is **FuzzyPicker**: an inline, fzf-style fuzzy selector with a
faithful port of fzf's v2 ranking algorithm, match highlighting, preview panes, themes,
single and multi-select, and GraalVM native-image support.

> **Status:** v0.1.0. Published on GitHub. Not yet on Maven Central — it depends on
> a Tamboui snapshot, which Central won't accept (see [Releasing](#releasing)).

## Requirements

- Java 25+
- Tamboui 0.4.x (the library depends on `tamboui-toolkit` only)

## Install

garnish depends only on `tamboui-toolkit`. You pick a terminal backend in your own
application (the demo uses `tamboui-jline3-backend`).

```xml
<dependency>
  <groupId>me.neveux</groupId>
  <artifactId>garnish</artifactId>
  <version>0.1.0</version>
</dependency>
```

Snapshots come from the Sonatype snapshot repository:

```xml
<repository>
  <id>sonatype-snapshots</id>
  <url>https://central.sonatype.com/repository/maven-snapshots/</url>
  <snapshots><enabled>true</enabled></snapshots>
</repository>
```

> **Note**: garnish depends on `tamboui-toolkit`, which is currently published as a
> snapshot. Both artifacts resolve from the Sonatype snapshot repository shown above.
> A stable release will follow once tamboui reaches GA.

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

Built-in themes (`PickerTheme.dracula()`, `gruvbox()`, `monochrome()`, `defaults()`) bundle
the styles; derive your own with `withMatch(...)` / `withSelectedRow(...)`. Theme fields left
null fall through to CSS and then the built-in defaults.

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

The release plumbing (sources/javadoc jars, GPG signing, Central publishing) lives behind
the `release` profile. Publishing to Maven Central is blocked until Tamboui ships a
non-snapshot release, since Central rejects artifacts that resolve a `-SNAPSHOT`
dependency. Until then garnish is consumed from the snapshot repo or built locally with
`mvn install`.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). The fzf algorithm port is **clean-room** — derived
from the documented algorithm and constants, never copied from fzf's source.

## License

[MIT](../LICENSE).
