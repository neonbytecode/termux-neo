# UI Design System

Termux Neo treats the app interface and terminal color palette as independent choices. Changing a UI design restyles tabs, drawers, settings, the command launcher, floating controls, typography, spacing, motion, and system bars without restarting or replacing terminal sessions.

## Included designs

| Design | Visual language | Best for |
| --- | --- | --- |
| Neo | Angular neon surfaces, glow, and optional scanlines | The signature high-energy experience |
| Morphism Glass macOS | Translucent rounded panels and platform blur | Layered, desktop-inspired workflows |
| Aurora Studio | Luminous gradients and spacious controls | Creative work and large displays |
| Mono Terminal | Dense monochrome square controls with no motion | Keyboard-first terminal work |
| Solarized Focus | Quiet soft surfaces and reading-oriented contrast | Long sessions and reduced visual fatigue |
| High Contrast | Strong borders, minimal decoration, and no motion | Accessibility and difficult lighting |

Every design supplies light and dark semantic colors. Terminal ANSI themes remain separately configurable.

## Architecture

- `NeoUiDesign` is the stable, persisted design descriptor. IDs must never be renamed without migration code.
- `NeoDesignScheme` resolves semantic color roles; UI code should not introduce raw theme colors.
- `NeoSurfaceFactory` builds design-specific backgrounds and interaction states.
- `NeoEffects` gates blur, glow, scanlines, and motion for device capability and reduced-motion preferences.
- `ChromeController` applies the selected design to the activity chrome. Individual surfaces reuse the same scheme and factory.
- `NeoWindowClass` drives compact, medium, and expanded sizing rather than device-name checks.

## Adding a design

Add a descriptor and light/dark schemes, then define its surfaces in `NeoSurfaceFactory`. Keep text contrast at least 4.5:1, touch targets at least 48dp, and provide a low-effects fallback. Update `NeoDesignSchemeTest` and run:

```sh
./gradlew :app:testDebugUnitTest --tests com.termux.app.NeoDesignSchemeTest
scripts/visual-matrix.sh --serial emulator-5554
```

The visual matrix captures terminal, launcher, and drawer states for all designs in both system modes across compact, medium, and large windows. Review output in `build/visual-matrix/`; only intentionally approved references belong in `docs/screens/`.
