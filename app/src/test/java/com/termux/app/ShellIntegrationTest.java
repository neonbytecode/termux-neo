package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class ShellIntegrationTest {
    @Test public void recognizesPromptAndCommandMarkers() {
        assertEquals(ShellIntegration.Event.PROMPT_START, ShellIntegration.event("133;A"));
        assertEquals(ShellIntegration.Event.COMMAND_START, ShellIntegration.event("133;B"));
        assertEquals(ShellIntegration.Event.COMMAND_END, ShellIntegration.event("133;D;2"));
        assertEquals(ShellIntegration.Event.WORKING_DIRECTORY, ShellIntegration.event("7;file://localhost/tmp"));
    }

    @Test public void parsesOnlyValidExitStatuses() {
        assertEquals(Integer.valueOf(0), ShellIntegration.exitStatus("133;D;0"));
        assertEquals(Integer.valueOf(127), ShellIntegration.exitStatus("133;D;127"));
        assertNull(ShellIntegration.exitStatus("133;D;bad"));
        assertNull(ShellIntegration.exitStatus("133;A"));
    }
}
