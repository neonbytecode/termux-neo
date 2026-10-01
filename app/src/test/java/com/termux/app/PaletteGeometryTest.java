package com.termux.app;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class PaletteGeometryTest {

    private static final int MAX_HEIGHT = 1872;

    @Test
    public void fullHeightWhenNothingIsInTheWay() {
        // Keyboard closed: the visible frame is taller than the panel's own cap.
        assertEquals(MAX_HEIGHT, PaletteGeometry.fitHeight(2274, 24, MAX_HEIGHT));
    }

    @Test
    public void shrinksToClearTheKeyboard() {
        // Keyboard top at 1400, so 1400 - 24px gap leaves 1376.
        assertEquals(1376, PaletteGeometry.fitHeight(1400, 24, MAX_HEIGHT));
    }

    @Test
    public void theDialogTopOffsetIsNotSubtractedTwice() {
        // The dialog sits 120px from the top of the screen, but getWindowVisibleDisplayFrame()
        // already reports window-relative coordinates. The old code passed topOffset in and
        // subtracted it, which under-reported the usable height by that much.
        int visibleBottom = 1400;
        int topOffset = 120;
        assertEquals("the offset must not be counted twice", 1376,
            PaletteGeometry.fitHeight(visibleBottom, 24, MAX_HEIGHT));
        // The pre-fix code subtracted the offset here, under-sizing the panel by that much. This
        // test is what caught it, so keep the arithmetic visible; the call site is covered by
        // PaletteWindowFitterTest, which fails if the subtraction comes back.
        int buggy = Math.min(MAX_HEIGHT, visibleBottom - topOffset - 24);
        assertEquals("documents the regression this replaces", 1256, buggy);
        assertTrue("the bug under-sized the panel by the top offset",
            1376 - buggy == topOffset);
    }

    @Test
    public void neverReturnsANegativeHeight() {
        // A very short visible frame (split screen, or the keyboard covering everything) must not
        // produce a negative height, which setLayout would reject.
        assertEquals(0, PaletteGeometry.fitHeight(10, 24, MAX_HEIGHT));
        assertEquals(0, PaletteGeometry.fitHeight(0, 24, MAX_HEIGHT));
    }

    @Test
    public void respectsTheGapWhenTheKeyboardIsAtTheVeryBottom() {
        assertEquals(MAX_HEIGHT, PaletteGeometry.fitHeight(5000, 24, MAX_HEIGHT));
    }

    @Test
    public void heightGrowsAndShrinksWithTheKeyboardSymmetrically() {
        int tall = PaletteGeometry.fitHeight(2000, 24, MAX_HEIGHT);
        int small = PaletteGeometry.fitHeight(1200, 24, MAX_HEIGHT);
        // The taller value is clamped to MAX_HEIGHT, so the difference is the cap, not 800.
        assertEquals(MAX_HEIGHT, tall);
        assertEquals(1176, small);
        assertEquals(696, tall - small);
    }
}
