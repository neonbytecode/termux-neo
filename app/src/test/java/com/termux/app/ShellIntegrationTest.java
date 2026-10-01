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

    @Test public void decodesOnlyLocalOsc7Directories() {
        assertEquals("/data/data/com.termux/files/home/My Folder",
            ShellIntegration.workingDirectory("7;file://localhost/data/data/com.termux/files/home/My%20Folder"));
        assertEquals("/tmp", ShellIntegration.workingDirectory("7;file:///tmp"));
        assertNull(ShellIntegration.workingDirectory("7;https://example.com/tmp"));
        assertNull(ShellIntegration.workingDirectory("7;file://remote-host/tmp"));
        assertNull(ShellIntegration.workingDirectory("7;not a URI"));
    }
}
