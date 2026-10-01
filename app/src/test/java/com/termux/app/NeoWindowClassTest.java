package com.termux.app;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class NeoWindowClassTest {
    @Test public void widthUsesAvailableWindowBreakpoints() {
        assertEquals(NeoWindowClass.Size.COMPACT, NeoWindowClass.width(599));
        assertEquals(NeoWindowClass.Size.MEDIUM, NeoWindowClass.width(600));
        assertEquals(NeoWindowClass.Size.EXPANDED, NeoWindowClass.width(840));
        assertEquals(NeoWindowClass.Size.LARGE, NeoWindowClass.width(1200));
        assertEquals(NeoWindowClass.Size.EXTRA_LARGE, NeoWindowClass.width(1600));
    }

    @Test public void heightUsesCompactMediumAndExpandedBreakpoints() {
        assertEquals(NeoWindowClass.Size.COMPACT, NeoWindowClass.height(479));
        assertEquals(NeoWindowClass.Size.MEDIUM, NeoWindowClass.height(480));
        assertEquals(NeoWindowClass.Size.EXPANDED, NeoWindowClass.height(900));
    }
}
