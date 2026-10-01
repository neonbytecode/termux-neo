# Neon visual QA matrix

Use the clean-install smoke workflow to capture and review these states before merging visual changes.

## Required matrix

| Surface | Compact phone | Medium tablet/foldable | Expanded desktop window |
| --- | --- | --- | --- |
| Terminal and tab strip | portrait, landscape | portrait, landscape | resizable window |
| Command palette | closed, search, category expanded | keyboard visible | mouse/keyboard navigation |
| Drawer and settings | light, dark | light, dark | light, dark |
| Morphism Glass | effects on, reduced motion | effects on, reduced motion | effects on, reduced motion |

## Review checklist

- Text remains readable at 1.0x, 1.3x, and 2.0x font scale.
- Interactive controls are at least 48dp and have TalkBack labels.
- The terminal remains the visual priority over decorative chrome.
- Glow and scanlines can be disabled without leaving broken borders or spacing.
- Keyboard, mouse, touch, and back navigation remain usable.
- No screenshot includes real secrets, shell history, tokens, or personal paths.

Store approved references in this directory using a stable name such as
`morphism-glass-expanded-dark-palette.png`.

Run `scripts/visual-matrix.sh --serial emulator-5554` after the clean-install smoke test to capture all six UI designs in light/dark mode at compact, medium, and large window classes. The script is emulator-only, restores display overrides on exit, and writes 108 review images under `build/visual-matrix/` without replacing approved references.
