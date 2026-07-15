# garnish — Project Conventions

## Overview

Personal Tamboui component library. Module layout:
- `garnish/` — the library (`me.neveux.garnish` package root)
- `garnish-demo/` — demo app that consumes garnish as a dependency

## Commands

Run tests (requires Java 25 on `PATH` or `JAVA_HOME` set to JDK 25):
```
mvn verify
```

Run the demo:
```
cd garnish-demo && ./run.sh
```

## Java Conventions

### File headers
Every source file starts with the MIT SPDX block:
```java
/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
```

### Language features
- Target Java 25. Use `Locale.of("tag")` not `new Locale(...)` (deprecated constructor).
- `var` for local inference where the type is obvious from the RHS.
- Sealed interfaces for algebraic types; exhaustive `switch` patterns (no default arm).
- `final` on every implementation class not designed for extension.
- Interfaces for extension points; no abstract classes.

### Records
- Use records for all value/data types.
- Arrays in records: clone in the compact constructor AND clone again in the accessor.
  The sentinel pattern avoids allocation for the common empty case:
  ```java
  private static final int[] NO_POSITIONS = new int[0];
  public MatchResult { positions = (positions == null || positions.length == 0) ? NO_POSITIONS : positions.clone(); }
  public int[] positions() { return positions.length == 0 ? NO_POSITIONS : positions.clone(); }
  ```
- Always override `equals`, `hashCode`, and `toString` on records with array fields
  (auto-generated implementations use reference equality for arrays).

### Null safety
- Fluent builder setters normalize null to a safe default — never store raw null:
  `this.prompt = prompt != null ? prompt : "";`
- Record compact constructors normalize null fields in the same way.
- `List.copyOf()` throws on null elements — use
  `Collections.unmodifiableList(new ArrayList<>(items))` when the source may contain nulls.
- Return `Optional` for absent values; never return null from a public API method.

### Unicode and locale
- Always iterate strings as code points: `s.codePoints().toArray()`.
  Positions in `MatchResult` index code points, not UTF-16 `char` offsets.
- Always pass `Locale.ROOT` to case-folding calls:
  `s.toLowerCase(Locale.ROOT)` — never the no-arg form.
  Reason: Turkish locale maps 'I' → 'ı', breaking ASCII case-insensitive matching.

### Collections
- `List.of()` for small, known-non-null immutable lists.
- `List.copyOf()` only when the source is guaranteed null-free.
- `LinkedHashSet` when insertion order must be preserved (e.g. multi-select toggle order).

### Optional
- `match()` and similar query methods return `Optional<T>`, never null.
- In tests, use `orElseThrow()` to surface unexpected empty results, not `.get()`.

### Javadoc
- Full Javadoc on all public API types and methods: `@param`, `@return`, `@throws`.
- Record-level Javadoc documents each component via `@param` on the class.
- Nested implementation records inside an interface/class get at least a one-line summary.
- Use `{@code ...}` for inline code, `{@link ...}` for cross-references,
  `<pre>{@code ... }</pre>` for usage examples.
- Private/package-private methods: no Javadoc unless the why is non-obvious.

### Smart-case matching
- `CaseMode.SMART.isCaseSensitive(pattern)` triggers on any uppercase character present
  in the pattern — all-uppercase patterns (e.g. `'INSTALL`) are case-sensitive, not
  case-insensitive. This matches fzf smart-case semantics. `GrammarMatcher` literal
  terms rely on this — a "require both upper and lower" implementation breaks all-caps
  queries by treating them as case-insensitive.
- The Turkish-locale trap (I→ı) is orthogonal to smart-case: it only surfaces when
  folding actually occurs, so locale tests must force `CaseMode.INSENSITIVE` —
  `SMART` + an uppercase query is case-sensitive and skips folding entirely.

### Testing
- JUnit 6 + AssertJ. No Hamcrest, no Mockito unless unavoidable.
- `@DisplayName` on the test class and on every `@Test` method.
- `@Nested` to group related cases; outer class name = class under test.
- Method naming: `subject_expectedBehavior` or `subject_expectedBehavior_whenCondition`.
- No mocks inside the fuzzy/grammar/picker packages — test real implementations.
- Locale-sensitive tests: save the default locale and restore it in `finally`, not `@AfterEach`.
  ```java
  Locale original = Locale.getDefault();
  try { Locale.setDefault(Locale.of("tr", "TR")); ... }
  finally { Locale.setDefault(original); }
  ```
