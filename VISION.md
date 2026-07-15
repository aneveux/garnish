# garnish — Vision

## Purpose
Garnish is my personal Tamboui component library for CLI and TUI applications I build. I made it public because I appreciate the birth of a terminal application framework in Java.

## Target Users
Developers building CLI and TUI applications with Tamboui who are missing some components and happen to find them here. I don't aim to provide a full-fledged component catalog — this is my personal collection that I'm happy to share.

## Principles
1. **Composable:** Components follow Tamboui's architecture, standards, and good practices; they embed naturally into any layout.
2. **GraalVM native-first:** No subprocess, no C interop — every component compiles to a native image trivially.
3. **Configurable:** Behaviour and presentation are separated from runtime state; components are configurable and reusable.
4. **Well-tested:** Automated tests cover behaviour, not internals.

## Non-Goals
- Providing features not directly related to TUI and CLI components. Some algorithms tightly linked to a specific UI component may be implemented, but the library won't handle things like data storage or general-purpose utilities.
- Providing a complete, exhaustive component catalog.

## Constraints
- As few dependencies as possible.
- GraalVM compatible — every component must compile to a native image without extra configuration.
- Automatically tested — no component ships without tests.
