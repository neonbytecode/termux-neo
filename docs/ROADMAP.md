# Termux Neo roadmap, Oct 2026 – Dec 2027

The detailed implementation backlog is maintained in [`NEON_ROADMAP_25_TASKS.md`](NEON_ROADMAP_25_TASKS.md).

## Context

Termux Neo is a private fork of `termux/termux-app` (repo `neonbytecode/termux-neo`, branch `neo/main`).
It is for **personal use first**; going public is a decision gate near the end, not an assumption.
Scope is the Android app only (desktop/Tauri, Zed and a shared design system are out of scope for now).

**Where we are (2026-10-01).** The fork is 16 commits ahead of upstream and 0 behind (+1,647/−112 lines, 37 files).
Upstream is active (latest commit 2026-09-26), so merge cost is the main long-term risk.
Already shipped:
- Cyberpunk 2077 dark theme and a modern light theme that follows the system mode.
- A theme picker with 8 named palettes; the app chrome follows the chosen theme.
- Always-visible cut-corner tab strip with clock/battery HUD, glow and scanlines.
- Fuzzy command palette: usage-ranked, snippets, shell-history search, `⌘` button.
- Opt-in neon prompt and banner, "Termux Neo" name and icon.
- 25+ unit tests covering ranking, parsing, status text and the prompt block.

**Goal.** Turn a good-looking fork into a dependable daily-driver terminal with a distinct feature set, without
becoming unmergeable from upstream. Order of work: *make it safe to change → make it excellent for daily use →
add differentiating features → harden → decide on going public.*

## Guiding principles

1. **Keep the diff small and isolated.** New behaviour goes in new classes (`app/.../*.java`); touch upstream files
   with short hooks. `TermuxActivity.java` (1,126 lines) is the merge hot spot, so it gets thinner, not fatter.
   *Correction after the first review:* the fork now edits **nine** upstream files, not one. Besides
   `TermuxActivity` they are `TermuxTerminalSessionActivityClient`, `TermuxTerminalViewClient`,
   `TermuxSessionsListViewController`, `activity_termux.xml`, `TerminalColorScheme`,
   `ExtraKeysConstants`, `TermuxPropertyConstants` and `values/strings.xml`. `TerminalColorScheme` is the
   expensive one: `sUseLightDefaults` and `sThemeOverride` are process-global mutable statics, so they will
   be a recurring conflict and a recurring source of cross-session surprises. Extract the theme lookup out of
   it before the next few upstream releases land.
2. **Tests before features.** Pure logic is extracted (as `PaletteSearch` was) so it can be unit tested.
3. **One verification loop.** Every change is checked on the emulator in dark and light, with a *clean* install.
4. **Personal-use defaults.** No telemetry, no network calls from our code, opt-in for anything that edits user files.

## Phase 0: Stabilise (Oct 2026, ~2 weeks) — done 2026-10-01

- **CI**: `.github/workflows/neo_ci.yml`, added to an existing `neo/main` push. Builds `assembleDebug` and
  runs both test modules. `workflow_dispatch` also runs the emulator smoke job. **Never observed green on
  GitHub yet** — the local runs pass, but CI itself is unverified.
- **Smoke script**: `scripts/smoke.sh`, clean-install only, refuses any serial that is not `emulator-*`.
  Passes locally in ~52 s.
- **Sync routine**: written up in `NEO.md`, with the conflict-prone files listed.
- **Fixed in review, not listed in the original plan:** an activity leak and post-`onStop` ticker restart
  in `SessionTabs`, an unbounded `~/.bash_history` read on the UI thread, `ChamferDrawable` alpha ignored
  for glow and scanlines, a deprecated `upload-artifact@v4`, and two palettes that failed WCAG AA
  (Solarized Light foreground, Catppuccin Latte cursor) — now caught by `TerminalThemesContrastTest`.

Still open from this phase:
- Explicit picker themes keep their own blue accent (except Cyberpunk 2077).
- The app name is "Termux Neo" only in English strings.
- No settings UI yet.
- Glow and scanlines do not yet respect reduce-motion.
- The abandoned release keystore is still at `~/.android/termux-neo-release.jks`.

## Phase 1: Foundations (Nov – Dec 2026)

Make the codebase cheap to extend.
1. **Extract chrome theming** out of `TermuxActivity` (`applyChromeColors`, `getChrome*`) into a `NeoTheme` /
   `ChromeController` class. `TermuxActivity` keeps one-line hooks. Reuse the existing `TerminalThemes`,
   `ChamferDrawable`, `SessionTabs`. *Why:* shrinks the merge surface.
2. **Design tokens.** Replace scattered colour/size literals (e.g. `7 * density`, `9 * density`, alpha `0x24`) with a small
   `NeoTokens` set (cut sizes, glow radius, alphas, spacing) so a theme tweak is a one-file change.
3. **Neo settings screen** (reuse the existing `SettingsActivity` / `root_preferences.xml` pattern):
   toggles for glow, scanlines, clock/battery HUD, tab strip visibility, default theme, palette history on/off;
   a "Reset palette usage" action. Persist with the existing `neo_theme` / `neo_palette` SharedPreferences.
4. **Theme import:** accept `~/.termux/colors.properties` as a named custom theme in the picker, then Base16 YAML.
   Reuses `TerminalColorScheme.updateWith`.
5. **Robolectric/instrumented tests** for `SessionTabs` and `CommandPalette` view logic (the app module already has
   Robolectric 4.10). Guard rails for the null-session and zero-session paths.
- **Exit criteria:** `TermuxActivity` has no Neo colour logic; settings screen toggles take effect live; tests ≥ 50.

## Phase 2: Terminal power tools (Q1 2027)

Daily-driver features, built on **shell integration** (OSC 133/OSC 7 markers emitted from the opt-in prompt block in
`NeonPrompt`), because most of these features need to know where commands start and end.
1. **Shell integration** (opt-in, extends `NeonPrompt`): prompt markers for command start/end, exit status and cwd.
   Parse them in the emulator layer (small hook near `TerminalEmulator`'s OSC handling) and expose an event stream.
2. **Jump between prompts**, **copy last command output**, **re-run last command** (palette commands + extra-key popups).
3. **Scrollback search** (palette → "Search scrollback"), highlighting matches in `TerminalView`.
4. **Snippets editor:** in-app list/add/edit of `~/.termux/snippets` (today it is edited with nano), with variables
   (`{clipboard}`, `{cwd}`).
5. **Palette expansion:** pinned/favourite commands, `pkg search/install` suggestions, recent directories (from OSC 7).
- **Exit criteria:** on the emulator, "copy last output" and "search scrollback" work after a multi-command session;
  integration is opt-in and removable (same marker-block pattern as the prompt).

## Phase 3: Workspaces and HUD (Q2 2027)

The differentiating, "cyberpunk HUD" layer.
1. **Workspaces:** save/restore a named set of sessions (names, cwds, startup commands) and switch between them from the palette.
2. **Richer HUD:** cwd and git branch for the current session (from OSC 7 + a cheap `git rev-parse` on prompt),
   exit-status pip on tabs, running/finished indicator replacing today's strike-through.
3. **Long-running command notifications** using the shell-integration end marker (Android notification only,
   no network).
4. **Per-session theme** override and a quick theme cycle gesture.
5. **Foldable/tablet layout:** optional split view of two sessions (only if Phase 2 events make it cheap).
- **Exit criteria:** workspaces survive app restart; HUD shows cwd/branch correctly in dark and light.

## Phase 4: Polish, accessibility and performance (Q3 2027)

1. **Accessibility audit, partly done.** Done: TalkBack labels for the `⌘` button, the tabs and the status
   readout, plus an automated WCAG AA contrast test over every palette (`TerminalThemesContrastTest`), which
   already caught two bad palettes. Still to do: respect system font scale, and disable glow and scanlines
   under reduce-motion — both are pure settings work once the settings screen from Phase 1 exists.
2. **Performance and battery:** profile glow (`BlurMaskFilter` is skipped below API 28), the 30 s HUD ticker, and palette
   history reads on the UI thread (cap already 128 KB; move off-thread if profiling says so).
3. **Visual QA matrix:** each theme × light/dark × phone/tablet screenshots stored under `docs/screens/` via the smoke script.
4. **Icon and branding pass:** monochrome themed icon, Android 13+ themed-icon support.
- **Exit criteria:** accessibility checklist passes; no frame drops on a mid-range device; docs updated.

## Phase 5: Decision gate and longevity (Q4 2027)

1. **Upstream strategy review:** measure merge pain over the year. If conflicts are low, keep merging; if high,
   convert the fork to a maintained **patch series** on top of upstream tags.
2. **Platform risk review:** Android keeps tightening exec-from-app-data (`targetSdk` is 28 and the SELinux domain differs by
   target). Document what breaks at each `targetSdk` bump and whether staying at 28 is still viable for personal use.
3. **Go/no-go on going public**, using a checklist: name/trademark check, unique package ID decision
   (changing `com.termux` means rebuilding the bootstrap packages), release signing and key backup, GPLv3 source offer,
   F-Droid metadata, issue-triage capacity.
4. Retrospective and the 2028 plan.

## Cross-cutting

- **Quality gates for every PR to `neo/main`:** unit tests green, smoke script green, no new `TermuxActivity` growth beyond
  hook lines, dark+light screenshots attached.
- **Risks:** upstream merge conflicts (mitigate: isolation, monthly sync); Android exec restrictions (Phase 5 review);
  emulator quirks (clean installs only); disk space on the dev Mac (the AVD plus image is ~6 GB).
- **Explicitly out of scope:** desktop/Tauri app, Zed extension, shared design-system repo, Play Store distribution, any telemetry.

## Verification (how each phase is proven)

- **Build and tests:** `JAVA_HOME=<JDK 21> ANDROID_HOME=<sdk> ./gradlew assembleDebug :app:testDebugUnitTest :terminal-emulator:testDebugUnitTest`
  (JDK 26 is too new for this AGP; NDK 29.0.14206865 is required).
- **Emulator:** AVD `neo35`, always target `emulator-5554` explicitly (two physical devices are also attached; never touch them).
  Clean install, then check: bootstrap completes, tab strip + HUD, palette via `⌘` / Ctrl+Alt+O / swipe on ESC, theme picker,
  drawer via Ctrl+Alt+→, light and dark via `adb shell cmd uimode night yes|no`.
- **Per-phase exit criteria** above are the acceptance tests.
