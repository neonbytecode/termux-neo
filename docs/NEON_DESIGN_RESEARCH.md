# Neon Premium UI Research

## Research basis

This review covered the current Termux Neo implementation, Android's current adaptive UI guidance, Material 3 adaptive components, Acode's editor-oriented workflows, and Termux's terminal conventions. The primary references are [Android window size classes](https://developer.android.com/develop/adaptive-apps/guides/use-window-size-classes), [Material 3 Adaptive](https://developer.android.com/jetpack/androidx/releases/compose-material3-adaptive), [Android adaptive layout guidance](https://developer.android.com/design/ui/mobile/guides/layout-and-content/adapt-layout), [Acode](https://github.com/Acode-Foundation/Acode), and [Acode themes](https://docs.acode.app/user-guide/settings/themes).

## Findings

- The terminal canvas must remain fast, readable, keyboard-friendly, and visually subordinate to the command output. Decorative effects must never reduce contrast or steal focus.
- The app already has a strong foundation: selectable visual languages, terminal-aware palettes, session tabs, a command palette, custom tokens, and accessibility/contrast tests.
- The current UI is View-based and uses custom drawables. Compose is not currently a dependency. Rewriting the terminal surface for Compose would expand merge risk and provide little user value.
- Android layouts must respond to available window space, not device labels. Compact, medium, expanded, large, and extra-large widths should drive navigation, tab density, palette width, and split-session behavior.
- Acode demonstrates the value of discoverable editor workflows and separate app/editor themes. Neon should apply the same separation to app chrome, terminal palette, prompt, and syntax-oriented future tools.

## Design direction

Use a hybrid Material 3 strategy: Material semantics, spacing, state layers, touch targets, contrast, dialogs, preferences, and adaptive navigation for app chrome; custom View rendering for the terminal, tab strip, HUD, glow, and scanlines. The Morphism Glass macOS style remains an optional theme, never the usability baseline.

Every theme should define semantic roles rather than scattered colors: background, surface, raised surface, text, muted text, accent, success, warning, error, selection, cursor, and terminal ANSI colors. Each role needs light/dark values, contrast tests, font-scale support, and reduced-motion behavior.

## Priority roadmap

1. Add Neo settings for theme, glow, scanlines, HUD, tab visibility, reduced motion, font scaling, and palette-history privacy.
2. Add compact/medium/expanded layout rules for tabs, command palette, drawer, and floating prompt controls.
3. Add screenshot coverage for every visual language in light/dark mode across phone, tablet, foldable, and desktop-sized windows.
4. Audit TalkBack order, keyboard navigation, touch targets, selection states, and large-font clipping.
5. Add richer terminal workflows only after shell integration makes command boundaries and working directories reliable.

## Quality bar

Premium means fast startup, no input latency, readable output, predictable commands, safe destructive actions, clean upgrades, and a coherent visual system. “Most starred” is an outcome to earn through reliability, documentation, screenshots, and user feedback—not a design claim we can guarantee in advance.
