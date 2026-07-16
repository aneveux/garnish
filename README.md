# garnish 🌿

[Tamboui](https://github.com/tamboui/tamboui) is a solid TUI toolkit for Java, but it stops at primitives — layouts, inputs, lists. garnish sits on top of it and provides higher-level, reusable components for building terminal UIs. Personal library; components get added when there's a real need.

![garnish FuzzyPicker demo](docs/demo.gif)

## Modules

| Module | Description |
|---|---|
| [`garnish`](garnish/) | The library — add this as a dependency. Provides reusable Tamboui components. See [garnish/README.md](garnish/README.md) for install and usage. |
| [`garnish-demo`](garnish-demo/) | Demo application — runs FuzzyPicker against a sample dataset so you can see it in action. |

## Maven repository

Every commit on `master` is published as an immutable version to a token-free Maven repo on GitHub Pages: [aneveux.github.io/garnish](https://aneveux.github.io/garnish/). See [garnish/README.md](garnish/README.md#install) for the install snippet.

## License

[MIT](LICENSE) — Antoine Neveux
