# The fuzzy matching algorithm

garnish's `FzfV2Matcher` is a clean-room port of fzf's `FuzzyMatchV2` algorithm. It
scores how well a query aligns as a subsequence of a candidate string and recovers
the matched character positions. This document explains how it scores, lists the
constants, and shows how to regenerate the golden regression corpus.

## Overview

Given a query and a candidate, matching happens in three steps:

1. **Subsequence check**: a fast forward pass rejects candidates that don't contain
   the query characters in order. This is the common case for non-matches and avoids
   the cost of the dynamic program.
2. **Dynamic program**: a Smith-Waterman-style DP with affine gap penalties finds the
   alignment that maximizes the score.
3. **Backtracking**: the DP records each cell's predecessor, so the matched positions
   are recovered by walking back from the best end cell.

The DP is `O(query length × candidate length)` in both time and memory.

## Scoring

The score rewards matches that look like what a human would consider a "good" match,
and penalizes scattered ones.

| Constant | Value | Meaning |
|---|---|---|
| `SCORE_MATCH` | 16 | Base reward for each matched character |
| `SCORE_GAP_START` | -3 | Penalty for opening a gap (run of unmatched chars) |
| `SCORE_GAP_EXTENSION` | -1 | Penalty for each additional gap character |
| `BONUS_BOUNDARY` | 8 | Match at a word boundary (`SCORE_MATCH / 2`) |
| `BONUS_BOUNDARY_DELIMITER` | 9 | Boundary after a delimiter (`/`, `,`, `:`, `;`, `\|`) |
| `BONUS_BOUNDARY_WHITE` | 10 | Boundary after whitespace or the string start |
| `BONUS_CAMEL_123` | 7 | Match at a camelCase hump or letter→digit transition |
| `BONUS_CONSECUTIVE` | 4 | Run of adjacent matched characters |
| `BONUS_FIRST_CHAR_MULTIPLIER` | 2 | Applied to the boundary bonus of the first matched char |

### Boundaries

A character is at a *boundary* when the character before it is a non-word character
(`/`, `-`, `_`, space, `.`, etc.) or the string start, or when it is an uppercase
letter following a lowercase one (a camelCase hump), or a digit following a letter.
Boundary matches score higher, so `gco` ranks `git checkout` above a mid-word match:
the `c` and `o` land on word starts.

The boundary bonus is graded by what precedes the match, mirroring fzf: a match after
whitespace (or the string start) scores highest, after a delimiter
(`/`, `,`, `:`, `;`, `|`) slightly less, and after any other non-word character less
again. This is what makes `app` rank `my-app/...` (delimiter boundary) and
`config/application.yaml` consistently with fzf.

### Consecutive runs

A run of adjacent matched characters is re-based to the boundary bonus of the run's
first character, so the whole run inherits the strength of where it began. A four-character
run starting at a word boundary therefore scores as a tight, well-anchored match rather
than decaying after the first character.

### Affine gaps

Gaps use an affine penalty: the first unmatched character in a gap costs
`SCORE_GAP_START`, and each subsequent one costs `SCORE_GAP_EXTENSION`. This makes one
long gap cheaper than several short ones, so a tight cluster of matches outranks the
same characters spread across the candidate.

## Case sensitivity

`CaseMode` controls comparison:

- `SMART` (default): case-insensitive unless the query contains an uppercase
  character, in which case it becomes case-sensitive. Mirrors fzf.
- `SENSITIVE`: always respects case.
- `INSENSITIVE`: always ignores case.

## Ranking and tiebreaks

`FuzzyMatcher.rank` orders matches by descending score. Ties break by ascending
candidate length (matching fzf's default), then by input order (stable). An empty
query is a special case: every candidate scores 0, so input order is preserved rather
than reordered by length.

## Golden corpus regression test

`GoldenCorpusTest` checks garnish against rankings frozen from real `fzf --filter`
(v0.73.1). The port is faithful, so it asserts **exact-order** parity per query: garnish
must rank the corpus identically to fzf. It also guards against corpus drift — every
expected line must exist in the corpus, and every corpus item garnish rejects must also
be a non-match (so the reject set agrees with fzf, not just the match set).

Regenerate the oracle after changing the corpus (requires `fzf` on `PATH`):

```sh
cd garnish/src/test/resources/fuzzy
for q in gco config fzf git fbb app java; do
  printf '# query: %s\n' "$q"
  fzf --filter="$q" < corpus.txt
  printf '\n'
done > expected.txt
```

The corpus and expected files live in `garnish/src/test/resources/fuzzy/`.
