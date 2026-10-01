package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SessionHudStateTest {
    @Test public void reducesShellEventsIntoHudState() {
        SessionHudState state = SessionHudState.empty().reduce("7;file://localhost/data/data/com.termux/files/home");
        assertEquals("file://localhost/data/data/com.termux/files/home", state.workingDirectory);
        state = state.reduce("133;B");
        assertTrue(state.commandRunning);
        state = state.reduce("133;D;7");
        assertFalse(state.commandRunning);
        assertEquals(Integer.valueOf(7), state.lastExitStatus);
    }
}
