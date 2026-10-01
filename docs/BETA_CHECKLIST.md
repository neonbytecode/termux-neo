# Beta Release Checklist

## Build and compatibility

- [ ] Build from a clean clone with JDK 21 and `./gradlew assembleDebug`.
- [ ] Run app and terminal-emulator unit tests.
- [ ] Install on a clean Android 8 device/emulator and an Android 15+ device.
- [ ] Verify bootstrap installation, package install, session persistence, keyboard input, and file sharing.
- [ ] Run `scripts/upstream-audit.sh` and document divergence from Termux upstream.

## Neo experience

- [ ] Check every UI design in light/dark mode at 1.0x, 1.3x, and 2.0x font scale.
- [ ] Check phone portrait/landscape, tablet width, split screen, hardware keyboard, and TalkBack.
- [ ] Verify tabs, launcher categories, snippets, named workspaces, scrollback search, and shell prompt removal.
- [ ] Confirm proot/chroot state-changing commands are typed only and require explicit execution.
- [ ] Capture approved screenshots and record performance results from `PERFORMANCE_BASELINES.md`.

## Publication

- [ ] Update changelog, known limitations, migration notes, version code, and version name.
- [ ] Publish reproducible APK checksums and GPLv3-compliant corresponding source.
- [ ] Ensure bug reports request build/device/reproduction details but no secrets or private transcripts.
- [ ] Tag the exact tested commit; do not release from a dirty worktree.
