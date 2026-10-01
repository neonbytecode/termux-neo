# Performance Baselines

Termux Neo must remain responsive under long-running terminal workloads. Capture baselines on a representative low-end phone and a current flagship before each beta.

| Scenario | Target | Measurement |
|---|---:|---|
| Warm app launch | ≤ 750 ms | Macrobenchmark `StartupTimingMetric` |
| Palette open, 150 history items | ≤ 100 ms | System trace from shortcut to first frame |
| Scrollback query, 128 KiB transcript | ≤ 50 ms | Trace UI thread; output is capped at 500 lines/256 KiB |
| Tab switch, 20 sessions | No frame > 32 ms | Frame timeline |
| Idle terminal, effects enabled | No periodic CPU wakeups | 60-second system trace |

Record device, Android version, build SHA, theme, font scale, session count, and trace filename with every result. Compare Morphism Glass against Mono to isolate effect cost. Do not accept improvements measured only on debug emulators.

Use Android Studio Profiler or Perfetto for traces. Keep raw traces out of Git; attach them to the relevant issue or CI artifact.
