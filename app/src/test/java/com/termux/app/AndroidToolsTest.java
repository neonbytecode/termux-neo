package com.termux.app;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AndroidToolsTest {
    @Test public void installAndArgumentCommandsRequireReview() {
        for (boolean installed : new boolean[]{false, true}) {
            for (ShellAction item : AndroidTools.items(installed)) {
                if (item.command.contains("install") || item.title.endsWith("…")) assertFalse(item.title, item.enter);
            }
        }
    }

    @Test public void readOnlyStatusCommandsRunImmediately() {
        assertTrue(AndroidTools.items(true).get(0).enter);
        assertTrue(AndroidTools.items(true).get(5).enter);
    }
}
