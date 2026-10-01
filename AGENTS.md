# Repository Guidelines

## Project Structure & Module Organization

This repository is the Termux Neo Android app. The main application is in `app/`; shared Android utilities are in `termux-shared/`, terminal rendering in `terminal-view/`, and the emulator core in `terminal-emulator/`. Java production code lives under each module’s `src/main/`, JVM tests under `src/test/`, and Android resources under `src/main/res/`. CI and developer documentation are in `.github/`, `docs/`, `NEO.md`, and `scripts/`.

## Build, Test, and Development Commands

Run from the repository root:

```sh
./gradlew :app:assembleDebug              # Build debug APKs
./gradlew test                            # Run JVM tests for all modules
./gradlew :app:testDebugUnitTest          # Run app unit tests
./gradlew :terminal-emulator:test         # Run emulator-core tests
scripts/smoke.sh                          # Clean-install emulator smoke test
```

Use `scripts/smoke.sh --no-build` when APKs already exist. The smoke script intentionally refuses physical devices.

## Coding Style & Naming Conventions

Use four-space indentation for Java and Groovy, standard Android naming (`PascalCase` classes, `camelCase` methods/fields, `UPPER_SNAKE_CASE` constants), and small focused classes. Keep UI behavior in app-layer classes and terminal behavior in terminal modules. Prefer testable pure helpers for ranking, parsing, and color logic. Run `git diff --check` before committing.

## Testing Guidelines

Tests use JUnit 4, Robolectric, and module JVM test tasks. Name tests after the behavior they verify, such as `PaletteSourcesTest` or `TerminalThemesContrastTest`. Add regression tests for parsing, palette/theme data, lifecycle behavior, and accessibility-sensitive logic. Validate UI changes with a clean emulator install and dark/light smoke coverage when possible.

## Commit & Pull Request Guidelines

Use imperative, focused commit subjects, for example `Add selectable Morphism Glass interface`. Keep unrelated features in separate commits. Pull requests should explain user-visible behavior, list verification commands, mention emulator/device coverage, and include screenshots for visual changes. Preserve existing local work and coordinate before editing shared hot-spot files such as `TermuxActivity.java`.

## Security & Configuration Tips

Never commit keystores, tokens, shell history, generated APKs, or agent transcripts. Termux bootstrap and shell changes require extra care: verify clean-install behavior, permissions, and SELinux/logcat output before distribution.
