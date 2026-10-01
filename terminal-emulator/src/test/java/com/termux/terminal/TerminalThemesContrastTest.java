package com.termux.terminal;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Every built-in theme must be readable: text on its own background, and the cursor against that
 * background, both clear the WCAG AA threshold (4.5:1 for text, 3:1 for the cursor block).
 *
 * <p>This is the check that catches a light theme shipping a mid-grey "bright white", or a dark
 * theme whose cursor disappears into the background.
 *
 * <p>Colour maths is done by hand rather than through {@code android.graphics.Color}, since this
 * module runs plain JVM unit tests without Robolectric and its graphics methods would return zero.
 */
public class TerminalThemesContrastTest {

    private static final float MIN_TEXT_RATIO = 4.5f;
    private static final float MIN_CURSOR_RATIO = 3f;

    @Test
    public void everyThemeHasReadableTextOnItsBackground() {
        for (TerminalThemes.Theme theme : TerminalThemes.THEMES) {
            float ratio = contrast(theme.colors[16], theme.colors[17]);
            assertTrue(theme.name + " text " + hex(theme.colors[16]) + " on background "
                + hex(theme.colors[17]) + " is " + ratio + ":1, below " + MIN_TEXT_RATIO,
                ratio >= MIN_TEXT_RATIO);
        }
    }

    @Test
    public void everyThemeHasAVisibleCursor() {
        for (TerminalThemes.Theme theme : TerminalThemes.THEMES) {
            float ratio = contrast(theme.colors[18], theme.colors[17]);
            assertTrue(theme.name + " cursor " + hex(theme.colors[18]) + " on background "
                + hex(theme.colors[17]) + " is " + ratio + ":1, below " + MIN_CURSOR_RATIO,
                ratio >= MIN_CURSOR_RATIO);
        }
    }

    /**
     * The default light palette that follows the system light mode, used when the picker is on
     * "Auto". Checked too, because it is a shipped palette and shipped palettes rot.
     */
    @Test
    public void lightPaletteIsReadable() {
        int[] light = TerminalThemes.lightPalette();
        float text = contrast(light[16], light[17]);
        assertTrue("light palette text " + hex(light[16]) + " on " + hex(light[17])
            + " is " + text + ":1, below " + MIN_TEXT_RATIO, text >= MIN_TEXT_RATIO);
        float cursor = contrast(light[18], light[17]);
        assertTrue("light palette cursor " + hex(light[18]) + " on " + hex(light[17])
            + " is " + cursor + ":1, below " + MIN_CURSOR_RATIO, cursor >= MIN_CURSOR_RATIO);
    }

    /** Black and white slots that collapse to one colour break dim/bright output. */
    @Test
    public void everyThemeHasDistinctBlackAndWhiteSlots() {
        for (TerminalThemes.Theme theme : TerminalThemes.THEMES) {
            assertTrue(theme.name + " dim black equals bright black", theme.colors[0] != theme.colors[8]);
            assertTrue(theme.name + " dim white equals bright white", theme.colors[7] != theme.colors[15]);
        }
    }

    /** Every colour must be fully opaque, or it renders washed out over the background. */
    @Test
    public void everyThemeColourIsOpaque() {
        for (TerminalThemes.Theme theme : TerminalThemes.THEMES) {
            for (int i = 0; i < theme.colors.length; i++) {
                assertTrue(theme.name + " colour " + i + " (" + hex(theme.colors[i]) + ") is translucent",
                    ((theme.colors[i] >>> 24) & 0xff) == 0xff);
            }
            assertTrue(theme.name + " accent is outside the colour array", theme.accent == 0
                || ((theme.accent >>> 24) & 0xff) == 0xff);
        }
    }

    /** WCAG relative-luminance contrast ratio between two opaque ARGB colours. */
    static float contrast(int first, int second) {
        double a = luminance(first), b = luminance(second);
        double lighter = Math.max(a, b), darker = Math.min(a, b);
        return (float) ((lighter + 0.05) / (darker + 0.05));
    }

    private static double luminance(int argb) {
        return 0.2126 * linear(red(argb)) + 0.7152 * linear(green(argb)) + 0.0722 * linear(blue(argb));
    }

    private static double linear(int channel) {
        double c = channel / 255.0;
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static int red(int argb) {
        return (argb >> 16) & 0xff;
    }

    private static int green(int argb) {
        return (argb >> 8) & 0xff;
    }

    private static int blue(int argb) {
        return argb & 0xff;
    }

    private static String hex(int argb) {
        return String.format("#%08X", argb);
    }
}