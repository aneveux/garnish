# garnish

A component library for [Tamboui](https://github.com/tamboui/tamboui). The first
component is **FuzzyPicker**, an inline fzf-style fuzzy selector.

It runs in the normal terminal flow (no alternate screen), ranks candidates with a
clean-room port of fzf's v2 algorithm, highlights matched characters, does single
and multi-select, and compiles to a GraalVM native image.

## Install

garnish depends only on `tamboui-toolkit`. You pick a terminal backend in your own
application (the demo uses `tamboui-jline3-backend`).

```xml
<dependency>
  <groupId>dev.uilab</groupId>
  <artifactId>garnish</artifactId>
  <version>0.1.0-SNAPSHOT</version>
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

## Embedding in a Tamboui app

`FuzzyPicker` is a Tamboui element, so it composes into any layout and is driven by
an `InlineToolkitRunner` (or `InlineApp`). The blocking helpers above are built on
top of exactly this:

```java
var picker = Garnish.fuzzyPicker(commands)
    .prompt("❯ ")
    .placeholder("Fuzzy-find a command…")
    .height(12)
    .highlightColor(Color.CYAN)
    .onSelect(this::run)
    .onCancel(this::quit);

runner.run(() -> column(text("Commands").bold(), picker));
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
| `height(int)` | `10` | initial inline height (grows as needed) |
| `highlightColor(Color)` | cyan | color of the selected row |
| `matchStyle(Style)` | bold yellow | style of matched characters |
| `caseMode(CaseMode)` | `SMART` | `SMART` / `SENSITIVE` / `INSENSITIVE` |
| `matcher(FuzzyMatcher)` | fzf v2 | swap the ranking algorithm |
| `sort(boolean)` | `true` | `false` filters only, keeping input order |
| `multiSelect(boolean)` | `false` | Tab toggles, `onSelectMany` returns the set |
| `onSelect(Consumer<T>)` | (none) | called with the chosen item |
| `onSelectMany(Consumer<List<T>>)` | (none) | called with the toggled set |
| `onCancel(Runnable)` | (none) | called on Esc |

## Styling with CSS

| Selector | Targets |
|---|---|
| `FuzzyPicker` | the container |
| `FuzzyPicker-match` | matched characters within a row |
| `ListElement-item:selected` | the highlighted row |
| `TextInputElement-cursor`, `TextInputElement-placeholder` | the query field |

```css
FuzzyPicker-match { color: green; text-style: bold; }
```

A programmatic `matchStyle(...)` overrides CSS. Leave it unset (or pass `null`) to let
CSS apply.

## How the matching works

The matcher ports fzf's v2 algorithm: a Smith-Waterman dynamic program with affine
gap penalties, boundary and camelCase bonuses, and rewards for consecutive matches.
It exposes both the score and the matched character positions, which is what drives
the highlighting. For the full details, see [docs/algorithm.md](../docs/algorithm.md).

## Demo

```sh
./garnish-demo/run.sh            # JVM
./garnish-demo/run.sh --native   # GraalVM native image
```

## License

MIT.
