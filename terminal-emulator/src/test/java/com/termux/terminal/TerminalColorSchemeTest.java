package com.termux.terminal;

import org.junit.After;
import org.junit.Test;

import java.util.Properties;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;


/**
 * Covers how {@link TerminalColorScheme} turns the two process-global theme switches
 * ({@code sUseLightDefaults}, {@code sThemeOverride}) into a palette.
 *
 * <p>These are static and shared by every session in the process, so the ordering rules matter:
 * a user's own {@code colors.properties} must win over the picked theme, and the picked theme
 * must win over the light/dark default.
 */
public class TerminalColorSchemeTest {

    @After
    public void clearStatics() {
        TerminalColorScheme.sUseLightDefaults = false;
        TerminalColorScheme.sThemeOverride = null;
    }

    private static int[] solarized() {
        int[] colors = TerminalThemes.colorsFor("Solarized Light");
        assertNotNull("expected the Solarized Light theme", colors);
        return colors;
    }

    @Test
    public void darkDefaultAppliesWhenNoThemeIsPicked() {
        TerminalColorScheme scheme = new TerminalColorScheme();
        assertEquals(0xfff2f0dc, scheme.mDefaultColors[TextStyle.COLOR_INDEX_FOREGROUND]);
        assertEquals(0xfffcee0a, scheme.mDefaultColors[TextStyle.COLOR_INDEX_CURSOR]);
    }

    @Test
    public void lightDefaultsApplyInLightModeWithNoThemePicked() {
        TerminalColorScheme.sUseLightDefaults = true;
        TerminalColorScheme scheme = new TerminalColorScheme();
        int[] light = TerminalThemes.lightPalette();
        assertEquals(light[16], scheme.mDefaultColors[TextStyle.COLOR_INDEX_FOREGROUND]);
        assertEquals(light[17], scheme.mDefaultColors[TextStyle.COLOR_INDEX_BACKGROUND]);
        assertEquals(light[18], scheme.mDefaultColors[TextStyle.COLOR_INDEX_CURSOR]);
        for (int i = 0; i < 16; i++) {
            assertEquals("ANSI slot " + i, light[i], scheme.mDefaultColors[i]);
        }
    }

    @Test
    public void pickedThemeWinsOverTheLightDefault() {
        TerminalColorScheme.sUseLightDefaults = true;
        TerminalColorScheme.sThemeOverride = solarized();
        TerminalColorScheme scheme = new TerminalColorScheme();
        int[] theme = solarized();
        assertEquals(theme[16], scheme.mDefaultColors[TextStyle.COLOR_INDEX_FOREGROUND]);
        assertEquals(theme[17], scheme.mDefaultColors[TextStyle.COLOR_INDEX_BACKGROUND]);
        assertEquals(theme[18], scheme.mDefaultColors[TextStyle.COLOR_INDEX_CURSOR]);
    }

    @Test
    public void pickingADarkThemeInLightModeStillUsesTheTheme() {
        // The light/dark switch must not tint a palette the user picked explicitly.
        TerminalColorScheme.sUseLightDefaults = true;
        TerminalColorScheme.sThemeOverride = TerminalThemes.colorsFor("Tokyo Night");
        TerminalColorScheme scheme = new TerminalColorScheme();
        assertEquals(0xff1a1b26, scheme.mDefaultColors[TextStyle.COLOR_INDEX_BACKGROUND]);
    }

    @Test
    public void the256ColorCubeIsNotOverwrittenByATheme() {
        // A theme only carries 19 colors, so the xterm cube and grey ramp must survive it,
        // otherwise a program printing \e[38;5;196m gets a theme colour.
        TerminalColorScheme scheme = new TerminalColorScheme();
        assertEquals("xterm red", 0xffff0000, scheme.mDefaultColors[196]);
        assertEquals("grey ramp", 0xff808080, scheme.mDefaultColors[244]);
    }

    @Test
    public void usersOwnColorsPropertiesWinsOverThePickedTheme() {
        TerminalColorScheme.sThemeOverride = solarized();
        TerminalColorScheme scheme = new TerminalColorScheme();
        Properties props = new Properties();
        props.put("foreground", "#101010");
        scheme.updateWith(props);
        assertEquals(0xff101010, scheme.mDefaultColors[TextStyle.COLOR_INDEX_FOREGROUND]);
    }

    @Test
    public void changingTheBackgroundWithoutACursorPicksAReadableCursor() {
        // A white background needs a dark cursor, or the block cursor is invisible.
        TerminalColorScheme scheme = new TerminalColorScheme();
        Properties props = new Properties();
        props.put("background", "#ffffff");
        scheme.updateWith(props);
        assertEquals(0xff000000, scheme.mDefaultColors[TextStyle.COLOR_INDEX_CURSOR]);
    }

    @Test
    public void aDarkBackgroundWithoutACursorGetsAWhiteCursor() {
        TerminalColorScheme scheme = new TerminalColorScheme();
        Properties props = new Properties();
        props.put("background", "#101010");
        scheme.updateWith(props);
        assertEquals(0xffffffff, scheme.mDefaultColors[TextStyle.COLOR_INDEX_CURSOR]);
    }

    @Test
    public void perceivedBrightnessIsNotTheAndroidStub() {
        // Guards the reason getPerceivedBrightnessOfColor() avoids android.graphics.Color: under
        // the unit-test android.jar stubs it returns 0 for every input, which silently disabled
        // the cursor fallback above.
        assertEquals(255, TerminalColors.getPerceivedBrightnessOfColor(0xffffffff));
        assertEquals(0, TerminalColors.getPerceivedBrightnessOfColor(0xff000000));
        assertEquals(128, TerminalColors.getPerceivedBrightnessOfColor(0xff808080));
    }

    @Test
    public void anExplicitCursorPropertyIsNeverOverwritten() {
        TerminalColorScheme.sThemeOverride = solarized();
        TerminalColorScheme scheme = new TerminalColorScheme();
        Properties props = new Properties();
        props.put("background", "#ffffff");
        props.put("cursor", "#ff00ff");
        scheme.updateWith(props);
        assertEquals(0xffff00ff, scheme.mDefaultColors[TextStyle.COLOR_INDEX_CURSOR]);
    }

    @Test
    public void resetRestoresThePickedThemeAfterAProgramChangedColors() {
        // A program using OSC 4 changes mCurrentColors, not mDefaultColors, so a reset has to put
        // the theme back. This is the path taken when the system light/dark mode changes.
        // TerminalColors reads the process-wide COLOR_SCHEME, which is why the app has to push the
        // theme into it rather than only flipping the static and making a new scheme.
        TerminalColorScheme.sThemeOverride = solarized();
        TerminalColors.COLOR_SCHEME.updateWith(new Properties());
        TerminalColors colors = new TerminalColors();
        colors.tryParseColor(TextStyle.COLOR_INDEX_FOREGROUND, "#010203");
        assertEquals(0xff010203, colors.mCurrentColors[TextStyle.COLOR_INDEX_FOREGROUND]);
        colors.reset();
        assertEquals(solarized()[16], colors.mCurrentColors[TextStyle.COLOR_INDEX_FOREGROUND]);
    }

    @Test
    public void everyThemeSuppliesTheNineteenColorsResetCopies() {
        // reset() reads 19 values out of a theme array; a short one would throw inside the
        // constructor of every session.
        for (TerminalThemes.Theme theme : TerminalThemes.THEMES) {
            assertTrue(theme.name + " has too few colors", theme.colors.length >= 19);
            for (int i = 0; i < 19; i++) {
                assertEquals(theme.name + " color " + i + " is not opaque",
                    0xff, theme.colors[i] >>> 24);
            }
        }
    }
}
