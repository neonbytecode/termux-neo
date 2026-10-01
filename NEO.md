# Termux Neo

A personal fork of [termux/termux-app](https://github.com/termux/termux-app) with a cyberpunk / modern UI.
The package ID stays `com.termux` on purpose: the bootstrap packages hardcode `/data/data/com.termux`.
It conflicts with an installed Termux (same package and signing key), so uninstall that first.

## Features
- **Themes:** cyberpunk dark neon and modern light, following the system mode (`Auto`), plus Tokyo Night,
  Catppuccin Mocha/Latte, Dracula, Nord, Gruvbox Dark and Solarized Light.
  Long-press the terminal > More… > Theme. The whole UI (bars, extra keys, drawer, tabs) follows the pick.
  Your own `~/.termux/colors.properties` still overrides the chosen theme.
- **Command palette:** Ctrl+Alt+O, swipe up on ESC, or long-press > More… > Command palette.
- **Session tabs:** shown with two or more sessions. Tap to switch, long-press to rename, `+` for a new session.
- **Neon prompt (opt-in):** palette > "Install neon prompt" adds a marked block to `~/.bashrc`; the same
  command removes it.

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
