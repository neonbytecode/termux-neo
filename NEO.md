# Termux Neo

A personal fork of [termux/termux-app](https://github.com/termux/termux-app) with a cyberpunk / modern UI.
The package ID stays `com.termux` on purpose: the bootstrap packages hardcode `/data/data/com.termux`.
It conflicts with an installed Termux (same package and signing key), so uninstall that first.

## Features
- **Themes:** cyberpunk dark neon and modern light, following the system mode (`Auto`), plus Tokyo Night,
  Catppuccin Mocha/Latte, Dracula, Nord, Gruvbox Dark and Solarized Light.
  Long-press the terminal > More… > Theme. The whole UI (bars, extra keys, drawer, tabs) follows the pick.
  Your own `~/.termux/colors.properties` still overrides the chosen theme.
  Every palette is checked against WCAG AA contrast by `TerminalThemesContrastTest`.
- **Command palette:** Ctrl+Shift+P, Ctrl+Alt+O, swipe up on ESC, the `⌘` button in the tab strip,
  or long-press > More… > Command palette. Fuzzy search, usage-ranked results, snippets from
  `~/.termux/snippets` and shell-history search. Disk reads happen off the UI thread.
- **Session tabs:** always visible while a session exists. Tap to switch, long-press to rename,
  `+` for a new session. Clock and battery readout at the right end.
- **Neon prompt (opt-in):** palette > "Install neon prompt" adds a marked block to `~/.bashrc`,
  `~/.zshrc` and `~/.config/fish/config.fish`; the same command removes it.
- **Distro helpers:** palette entries for `proot-distro` (no root) and `chroot-distro` (root).
  Anything that installs, logs in or deletes is only typed, so you can read it before pressing Enter.

## Build
    export JAVA_HOME=<JDK 21> ANDROID_HOME=<sdk>
    ./gradlew assembleDebug
    ./gradlew :terminal-emulator:testDebugUnitTest :app:testDebugUnitTest

Needs NDK 29.0.14206865. JDK 26 is too new for this AGP; use JDK 21.

## Layout of the changes
- `terminal-emulator/.../TerminalThemes.java`, `TerminalColorScheme.java`: palettes and theme switching.
- `app/.../TermuxActivity.java` (`applyChromeColors`), `CommandPalette.java`, `SessionTabs.java`, `NeonPrompt.java`.
- `app/src/main/res/values*/colors.xml`, `themes.xml`: light and night app palettes.

Licensed GPLv3 like upstream. Upstream remote: `git fetch upstream`.

## Testing

- Unit tests: `./gradlew :app:testDebugUnitTest :terminal-emulator:testDebugUnitTest`
- Emulator smoke test (clean install, dark and light, palette and drawer screenshots, crash/SELinux log checks):
  `scripts/smoke.sh` (start the emulator first; it only accepts `emulator-*` serials).
- CI: `.github/workflows/neo_ci.yml` builds and tests every push and pull request on `neo/main`.
  Run it by hand from the Actions tab to also run the emulator smoke job.

## Accessibility

- The `⌘` button, the tabs and the status readout have TalkBack labels. Tabs announce their number,
  title and whether they are selected.
- The status readout's spoken form includes the battery level, which the visible `11:19 ▮100%` does not.
- Palette colours are contrast-tested, not eyeballed. If you add a palette, add it to
  `TerminalThemes.THEMES` and the test covers it.
- Not yet done: font-scale and reduce-motion handling for the glow and scanlines.

### Pitfall: do not update the app in place on the emulator
Repeated `adb install -r` over a running app was seen to leave new shells failing with
`exec(".../bin/login"): Permission denied` (the log showed the app moving to a stricter SELinux domain). A clean
uninstall and install fixed it. The smoke script always installs cleanly. The cause is not confirmed; check this
again on a real device before trusting in-place updates.

## Syncing with upstream

The fork is meant to merge cleanly, so keep changes in new classes and use short hooks in upstream files.
Do this about once a month:

    git fetch upstream
    git checkout -b sync/$(date +%Y-%m) neo/main
    git merge upstream/master        # resolve conflicts; the usual hot spots are listed below
    ./gradlew assembleDebug :app:testDebugUnitTest :terminal-emulator:testDebugUnitTest
    scripts/smoke.sh                 # then review the screenshots in build/smoke/
    git checkout neo/main && git merge --ff-only sync/$(date +%Y-%m) && git push

Likely conflict spots (files we edit): `TermuxActivity.java`, `TermuxTerminalSessionActivityClient.java`,
`TermuxTerminalViewClient.java`, `TermuxSessionsListViewController.java`, `activity_termux.xml`,
`TerminalColorScheme.java`, `ExtraKeysConstants.java`, `TermuxPropertyConstants.java`, `values/strings.xml`.
Record any non-trivial conflict and how it was resolved below so the next merge is faster.

### Sync log
- 2026-10-01: fork is 16 commits ahead of and 0 behind `upstream/master`.

## Roadmap

See `docs/ROADMAP.md` (Oct 2026 – Dec 2027).
The design research and premium UI quality bar are documented in `docs/NEON_DESIGN_RESEARCH.md`.
