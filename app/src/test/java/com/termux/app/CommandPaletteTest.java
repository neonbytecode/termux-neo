package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CommandPaletteTest {

    @Test
    public void nonSubsequenceDoesNotMatch() {
        assertEquals(-1, CommandPalette.score("new session", "xyz"));
        assertEquals(-1, CommandPalette.score("new session", "oi"));
    }

    @Test
    public void subsequenceMatches() {
        assertTrue(CommandPalette.score("new session", "nsess") >= 0);
        assertTrue(CommandPalette.score("toggle keyboard", "tk") >= 0);
    }

    @Test
    public void contiguousAndEarlierMatchesRankBetter() {
        // Lower score is better.
        assertTrue(CommandPalette.score("new session", "ne") < CommandPalette.score("rename session", "ne"));
        assertTrue(CommandPalette.score("settings", "set") < CommandPalette.score("reset terminal", "set"));
    }
}
