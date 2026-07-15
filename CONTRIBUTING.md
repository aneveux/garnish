# Contributing to garnish

Thanks for considering a contribution. garnish is a small, focused Tamboui component
library; the bar is correctness, a tight API, and tests for anything non-trivial.

## Building

```sh
mvn verify                          # compile, test, coverage gate (needs JDK 25)
mvn clean package -Pnative -pl garnish-demo -am  # build the garnish-demo native image
./garnish-demo/run.sh               # run the demo on the JVM
./garnish-demo/run.sh --native      # build and run the GraalVM native image
```

- **Java 25** is required (the project targets `release 25`). Set `JAVA_HOME` or ensure `java`/`mvn` resolve to JDK 25.
- Native builds need **GraalVM for JDK 25** (`GRAALVM_TOOLCHAIN` / `GRAALVM_HOME`).

## The fzf algorithm port is clean-room

`FzfV2Matcher` and `Scoring` are a **clean-room reimplementation** of fzf's `FuzzyMatchV2`,
derived from the *documented* algorithm and scoring constants. Do not copy, paste, or
transliterate fzf's Go source (`algo.go`) into this project — fzf is MIT-licensed, but
keeping the port clean-room avoids any license entanglement and is a hard rule here.

Correctness is pinned by `GoldenCorpusTest`, which asserts exact-order parity against real
`fzf --filter` (v0.73.1). If you change ranking, regenerate the corpus oracle (see
[docs/algorithm.md](docs/algorithm.md)) and explain the change.

## Conventions

- Functional style, early returns, small focused methods, immutability by default.
- Meaningful names over comments; no comments that restate the code.
- The `me.neveux.garnish.fuzzy` package has **zero Tamboui dependencies** — keep it that
  way (it stays unit-testable and native-trivial).
- The library depends on `tamboui-toolkit` only — **never a backend**. The app picks the
  backend.
- Tests: JUnit 6 + AssertJ. Assert public outcomes, not internals. Name tests
  `whatWhen_then` / `shouldX_whenY`.
- Keep diffs minimal and scoped to the change.

## Pull requests

- One logical change per PR.
- `mvn verify` must pass (tests + coverage gate).
- Add or update tests for behavior changes.
- Update the README config table and javadoc when you change the public API.
