# garnish — Decisions

Architecture Decision Records (ADRs). Each entry captures a significant
technical choice, its context, and its consequences.

When adding a new decision, use this format:

## ADR-NNN: Title

**Date:** YYYY-MM-DD
**Status:** proposed | accepted | deprecated | superseded by ADR-XXX

**Context:** What situation or problem prompted this decision?

**Decision:** What did we decide?

**Consequences:** What are the trade-offs? What becomes easier/harder?

---

## ADR-001: fzf v2 Clean-Room Java Port

**Date:** 2025-01-01
**Status:** accepted

**Context:** Garnish needs a trusted, reproducible fuzzy matching algorithm. Two options: (1) wrap the fzf binary via subprocess/JNI, or (2) implement the algorithm from scratch in Java.

**Decision:** Clean-room port of fzf v2 (Smith-Waterman DP with affine gap penalties, boundary bonuses, camelCase detection). No subprocess, no JNI, no dependency on the fzf binary.

**Consequences:** No subprocess overhead; scales to 10k+ candidates. GraalVM native image trivial. Exact-order parity with fzf v0.73.1 validated via golden corpus. Trade-off: algorithm maintenance burden when fzf upstream changes scoring constants.

---

## ADR-002: Sealed Term Interface + GrammarMatcher Composition

**Date:** 2025-01-01
**Status:** accepted

**Context:** Query grammar adds multiple term types (fuzzy, exact, prefix, suffix, negate). Must choose between enum+switch, sealed interface, or open class hierarchy.

**Decision:** Sealed interface `Term` with five record implementations. `GrammarMatcher` wraps any `FuzzyMatcher`, delegating fuzzy terms to the inner matcher. Grammar is opt-in via `.grammar(true)`.

**Consequences:** Compiler-enforced exhaustiveness. Composition over inheritance — any custom `FuzzyMatcher` implementation works with grammar. Fixed term set prevents careless extension.

---

## ADR-003: Code-Point Positions, Not UTF-16 Offsets

**Date:** 2025-01-01
**Status:** accepted

**Context:** Java strings are UTF-16. Emoji and non-BMP characters span multiple code units. Must decide what `MatchResult.positions()` returns.

**Decision:** `positions()` returns code-point indices. All matching operates on `codePoints().toArray()` arrays. Highlighting converts back to UTF-16 for Tamboui styling.

**Consequences:** Correct Unicode behavior — emoji in candidates don't corrupt highlight positions. Consumers needing UTF-16 offsets use `String.offsetByCodePoints()`. Small cost: code-point array extraction per match.

---

## ADR-004: Per-Query Filtered Cache with Explicit Config Invalidation

**Date:** 2025-01-01
**Status:** accepted

**Context:** Filtering 10k candidates on every Tamboui render tick would be prohibitive. Need a caching strategy that doesn't serve stale results after config changes.

**Decision:** Cache `filtered` list keyed by query string (`lastQuery`). Every configuration setter explicitly sets `lastQuery = null`, forcing a refilter on the next render tick.

**Consequences:** Keystroke latency acceptable — refilter only on query change. Config changes are safe — no stale-data bugs. Trade-off: callers who rapidly call setters (e.g., bulk config) trigger multiple invalidations (harmless but slightly wasteful).

---

## ADR-005: Multi-Select Toggled Set Survives Query Changes

**Date:** 2025-01-01
**Status:** accepted

**Context:** When a user filters to a subset, toggles items, then changes the query, should toggled items persist?

**Decision:** Toggled items persist. `LinkedHashSet<T> toggled` is never cleared on query change, matching fzf behavior. Only an explicit deselect or picker close clears it.

**Consequences:** Matches user expectation from fzf. Enables the pattern "mark a few, refine, mark more." Trade-off: items can be "invisibly toggled" (toggled but not in current filtered set) — on confirm, toggled items are returned even if not currently visible.
