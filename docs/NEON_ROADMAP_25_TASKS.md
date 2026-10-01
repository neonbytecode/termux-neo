# Neon Premium Termux: 30-Task Roadmap

## Summary and decisions

Build Termux Neo as a premium, UI-first Android terminal while preserving upstream compatibility and terminal performance.

- Use a hybrid Views + Material 3 approach.
- Keep terminal rendering and tab/HUD effects custom for performance.
- Do not migrate the whole app to Compose in this roadmap.
- Prioritize premium UI, accessibility, adaptive layouts, and daily-driver reliability.
- Keep networking, telemetry, and destructive automation opt-in.
- Preserve the `com.termux` package/bootstrap compatibility.
- Use Android window-size classes for phones, tablets, foldables, and desktop windows.

## Phase 1: Design-system foundation

### 1. Semantic design-token system

1. Inventory all colors and dimensions.
2. Define semantic roles for surfaces, text, accents, and states.
3. Move remaining literals into `NeoTokens`.
4. Add typography roles.
5. Add spacing, radius, elevation, border, and glow tokens.
6. Add light and dark token variants.
7. Add high-contrast fallback tokens.
8. Define minimum touch targets.
9. Remove duplicated color calculations.
10. Test token completeness and contrast.

### 2. Unified theme model

1. Extend `NeoUiDesign` into a complete descriptor.
2. Separate visual language from terminal palette.
3. Add metadata, previews, semantic roles, and effect support.
4. Define Cyberpunk, Morphism Glass, Aurora, Mono, Solarized, and accessibility themes.
5. Add system light/dark inheritance.
6. Add explicit user overrides.
7. Serialize themes by stable ID.
8. Fall back safely from unknown IDs.
9. Add future migration support.
10. Test every theme in both modes.

### 3. Premium settings center

1. Add a dedicated Neon settings category.
2. Add theme selection with previews.
3. Add glow control.
4. Add scanline control.
5. Add HUD control.
6. Add tab-strip control.
7. Add reduced-motion behavior.
8. Add font-scale and density options.
9. Add palette-history privacy controls.
10. Add reset-to-defaults and live preview.

### 4. Adaptive layout foundation

1. Record available window width and height.
2. Define compact, medium, expanded, large, and extra-large layouts.
3. Keep compact phones single-pane.
4. Add navigation rails on larger windows.
5. Add persistent session navigation on expanded windows.
6. Add two-pane session/workspace layouts.
7. Adapt command-palette width and height.
8. Adapt tab density and overflow.
9. Support split-screen, foldable, and resizable windows.
10. Add representative window-size tests.

### 5. Accessibility and input foundation

1. Audit TalkBack traversal order.
2. Add content descriptions to interactive chrome.
3. Support keyboard navigation everywhere.
4. Support mouse hover and click states.
5. Verify minimum touch targets.
6. Test 1.0x, 1.3x, and 2.0x font scales.
7. Remove large-font clipping.
8. Add high-contrast validation.
9. Disable animation and glow under reduced motion.
10. Add accessibility regression tests.

## Phase 2: Premium UI experience

### 6. Session tab redesign

1. Define compact, medium, and expanded tab layouts.
2. Display session title and status consistently.
3. Add active-session state.
4. Add unread/output activity state.
5. Add exit-status indicator.
6. Add close and overflow actions.
7. Add long-press rename affordance.
8. Add drag-to-reorder on larger screens.
9. Add accessible tab announcements.
10. Test zero, one, many, and long-named sessions.

### 7. Command launcher 2.0

1. Preserve fuzzy search.
2. Preserve recent-command ranking.
3. Add expandable categories.
4. Add favorites and pinned commands.
5. Add command descriptions.
6. Add keyboard shortcut hints.
7. Add safe/destructive badges.
8. Add command previews before execution.
9. Add empty, loading, and error states.
10. Add launcher screenshot and interaction tests.

### 8. Floating command controls

1. Define compact-phone FAB behavior.
2. Define tablet and desktop command-rail behavior.
3. Add long-press quick actions.
4. Add configurable launcher shortcuts.
5. Add terminal-context-aware actions.
6. Add session-aware command targeting.
7. Prevent overlap with keyboards and system bars.
8. Add safe drag positioning where appropriate.
9. Persist visibility preferences.
10. Test touch, keyboard, mouse, and TalkBack activation.

### 9. Morphism Glass implementation

1. Define glass surface roles.
2. Define opacity and blur limits.
3. Keep text readable over terminal content.
4. Add bordered glass cards.
5. Add glass drawer styling.
6. Add glass palette styling.
7. Add glass tab styling.
8. Disable expensive blur on unsupported devices.
9. Provide a reduced-effects fallback.
10. Compare performance against Neo and Mono themes.

### 10. Visual quality system

1. Create a screenshot matrix.
2. Cover every visual language.
3. Cover light and dark system modes.
4. Cover phone portrait and landscape.
5. Cover tablet and foldable widths.
6. Cover desktop-sized windows.
7. Cover empty and populated session states.
8. Cover palette, drawer, tabs, settings, and dialogs.
9. Store approved references under `docs/screens/`.
10. Require visual review for UI changes.

## Phase 3: Terminal power features

### 11. Optional shell integration

1. Define an opt-in prompt integration block.
2. Emit command-start markers.
3. Emit command-end markers.
4. Emit exit status.
5. Emit current working directory.
6. Support bash, zsh, and fish.
7. Make installation reversible.
8. Detect unsupported shells safely.
9. Parse markers without blocking rendering.
10. Test malformed, partial, and repeated markers.

### 12. Prompt navigation

1. Store command boundary positions.
2. Add previous-prompt navigation.
3. Add next-prompt navigation.
4. Add jump-to-last-command.
5. Add copy-last-command.
6. Add copy-last-output.
7. Add rerun-last-command as typed-only.
8. Show command exit status.
9. Handle cleared scrollback safely.
10. Add palette and keyboard actions.

### 13. Scrollback search

1. Add a search launcher action.
2. Define case-sensitive and insensitive modes.
3. Search visible and retained scrollback.
4. Highlight matches.
5. Navigate next and previous matches.
6. Preserve terminal input focus.
7. Add match-count feedback.
8. Handle large scrollback efficiently.
9. Add cancel and escape behavior.
10. Test ANSI color and wrapped-line cases.

### 14. Snippet manager

1. Parse the existing snippets format.
2. Add an in-app snippet list.
3. Add create, edit, duplicate, and delete.
4. Add snippet categories and tags.
5. Add clipboard and working-directory variables.
6. Add preview before insertion.
7. Keep execution opt-in.
8. Preserve the existing file format.
9. Add import/export.
10. Test malformed snippets and interrupted writes.

### 15. Package and command discovery

1. Add searchable package actions.
2. Add `pkg search` helpers.
3. Add safe install previews.
4. Add command aliases.
5. Add user-defined command templates.
6. Add per-command documentation links.
7. Add architecture-aware recommendations.
8. Mark network-requiring actions.
9. Require confirmation for installs.
10. Test offline and missing-package behavior.

## Phase 4: Workspaces and Linux environments

### 16. Workspace management

1. Define the workspace data model.
2. Store session names.
3. Store working directories.
4. Store startup commands as typed-only actions.
5. Store theme and layout preferences.
6. Add create, rename, duplicate, and delete.
7. Add restore-on-launch preference.
8. Handle missing directories gracefully.
9. Add workspace export/import.
10. Test corrupted and partial workspaces.

### 17. Rich session HUD

1. Show current working directory.
2. Show git branch when available.
3. Show command-running state.
4. Show last exit status.
5. Show background-process state.
6. Keep HUD optional.
7. Avoid polling-heavy implementations.
8. Update from shell-integration events.
9. Add compact and expanded HUD layouts.
10. Test long paths, detached sessions, and failures.

### 18. Proot-Distro manager

1. Detect whether `proot-distro` is installed.
2. Show installed containers.
3. Show cached images.
4. Add image search.
5. Add an install wizard.
6. Add rootfs/archive import.
7. Add login and run actions.
8. Add backup and restore workflows.
9. Add running-session controls.
10. Confirm destructive operations.

### 19. Chroot-Distro manager

1. Detect installation.
2. Detect root availability.
3. Explain root requirements clearly.
4. Show installed containers.
5. Add image search.
6. Add an install wizard.
7. Add login options.
8. Add backup, restore, and diff.
9. Handle permission and mount failures.
10. Never retain root credentials.

### 20. Android integration tools

1. Add optional Termux:API discovery.
2. Add long-command notifications.
3. Add clipboard actions.
4. Add transcript sharing/export.
5. Add file-picker integration.
6. Add external keyboard shortcuts.
7. Add optional vibration feedback.
8. Add battery-aware background behavior.
9. Label optional companion apps clearly.
10. Test missing permissions and plugins.

## Phase 5: Reliability and release readiness

### 21. Performance and battery hardening

1. Profile startup time.
2. Profile terminal rendering.
3. Profile glow and scanlines.
4. Profile palette opening.
5. Profile tab updates.
6. Cap background polling.
7. Avoid UI-thread disk reads.
8. Disable expensive low-end effects.
9. Add performance baselines.
10. Test long sessions and large output.

### 22. Security and privacy audit

1. Review exported Android components.
2. Review intent handling.
3. Review root-related actions.
4. Review command-injection boundaries.
5. Review shell-history storage.
6. Make palette history opt-out.
7. Avoid telemetry by default.
8. Review file permissions.
9. Add security documentation.
10. Run permission and intent audits.

### 23. Test and CI expansion

1. Keep pure command logic unit-tested.
2. Add launcher behavior tests.
3. Add settings persistence tests.
4. Add theme contrast tests.
5. Add accessibility checks.
6. Add screenshot tests.
7. Add adaptive layout tests.
8. Add emulator smoke coverage.
9. Add clean-install verification.
10. Require tests and screenshots for UI changes.

### 24. Upstream synchronization strategy

1. Track upstream monthly.
2. Keep custom features isolated.
3. Minimize edits to `TermuxActivity`.
4. Record every merge conflict.
5. Run the complete suite after merges.
6. Run clean-install smoke tests.
7. Compare terminal behavior against upstream.
8. Review target-SDK changes.
9. Preserve bootstrap compatibility.
10. Maintain a patch-series fallback.

### 25. Beta release and community growth

1. Define a stable beta feature set.
2. Produce screenshots for every major theme.
3. Publish setup and migration documentation.
4. Document known limitations.
5. Add bug-report instructions without telemetry.
6. Prepare reproducible debug builds.
7. Verify GPLv3 source distribution.
8. Create issue templates.
9. Measure stars, forks, installs, and qualitative feedback.
10. Use feedback to select the next cycle.

## Phase 6: Integrated power workflows

### 26. Live shell-event pipeline

1. Decode local OSC 7 working directories safely.
2. Route OSC 133 events to the owning session.
3. Keep one immutable HUD state per session.
4. Ignore malformed and remote-host payloads.
5. Avoid terminal-render-thread blocking.
6. Expose command-running and exit status to tabs.
7. Expire detached-session state.
8. Support integration disable/removal instantly.
9. Add parser and reducer fuzz cases.
10. Verify bash, zsh, and fish end to end.

### 27. Named workspace library

1. Preserve the latest-workspace shortcut.
2. Store up to 20 named snapshots locally.
3. Sort names predictably.
4. Add create and replace flows.
5. Add rename, duplicate, and delete flows.
6. Restore only after confirmation.
7. Add working directories and typed startup commands.
8. Add import/export with version validation.
9. Handle corruption per snapshot.
10. Test process death and upgrade migration.

### 28. Native snippet editor

1. Round-trip the existing snippets format.
2. Reject ambiguous names and multiline records.
3. Add atomic file replacement.
4. Add create and edit dialogs.
5. Add duplicate and delete actions.
6. Add categories and tags compatibly.
7. Preview variable expansion without executing.
8. Add import/export conflict handling.
9. Preserve manual comments where possible.
10. Test interrupted writes and malformed files.

### 29. Guided distro workflows

1. Add storage/tool/root preflight checks.
2. Separate no-root proot from root-only chroot.
3. Show architecture and image compatibility.
4. Preview every generated command.
5. Keep state-changing commands typed-only.
6. Add progress guidance without parsing fragile output.
7. Detect installed and running containers.
8. Add backup/restore destination validation.
9. Explain recovery for partial installs.
10. Test missing tools, storage, network, and root.

### 30. Beta quality dashboard

1. Track the release checklist in Git.
2. Record performance baselines by device.
3. Record security-audit findings and follow-ups.
4. Surface CI, emulator, and screenshot status.
5. Track upstream divergence and conflict hotspots.
6. Link known limitations to issues.
7. Verify source and APK reproducibility.
8. Publish checksums and migration notes.
9. Triage feedback without telemetry.
10. Promote only the exact tested commit.

## Implementation checkpoint: 2026-10-01

- Tasks 21–25 now have bounded launcher/search paths, audit documentation, CI script validation, a read-only upstream audit, performance targets, and a beta checklist.
- Tasks 26–30 have started with secure OSC 7 decoding, named workspace storage, snippet serialization, and release-quality documentation. Full emulator/device profiling and the remaining interactive managers stay gated on device validation.

## Acceptance gates

Every task must meet these gates:

- Focused unit tests pass.
- No new UI-thread disk or network work is introduced.
- Light and dark modes remain functional.
- Existing keyboard and terminal behavior remains intact.
- TalkBack and large-font behavior are checked.
- Destructive commands require explicit confirmation.
- UI-impacting changes pass clean-install emulator smoke tests.
- No unrelated files are committed.

## References

- [Android window size classes](https://developer.android.com/develop/adaptive-apps/guides/use-window-size-classes)
- [Material 3 Adaptive](https://developer.android.com/jetpack/androidx/releases/compose-material3-adaptive)
- [Android adaptive layout guidance](https://developer.android.com/design/ui/mobile/guides/layout-and-content/adapt-layout)
- [Acode](https://github.com/Acode-Foundation/Acode)
- [Acode theme documentation](https://docs.acode.app/user-guide/settings/themes)
