package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class NeonPromptTest {

    @Test
    public void installIsIdempotent() {
        String once = NeonPrompt.withBlock("alias ll='ls -l'\n");
        assertEquals(once, NeonPrompt.withBlock(once));
        assertTrue(once.startsWith("alias ll='ls -l'\n"));
    }

    @Test
    public void removeRestoresOriginal() {
        String original = "export FOO=1\nalias ll='ls -l'\n";
        assertEquals(original, NeonPrompt.withoutBlock(NeonPrompt.withBlock(original)));
    }

    @Test
    public void handlesEmptyAndMissingTrailingNewline() {
        assertEquals("", NeonPrompt.withoutBlock(NeonPrompt.withBlock("")));
        String noNewline = "export A=1";
        String installed = NeonPrompt.withBlock(noNewline);
        assertTrue(installed.contains("export A=1\n" + NeonPrompt.BEGIN));
        assertFalse(NeonPrompt.withoutBlock(installed).contains(NeonPrompt.BEGIN));
    }

    @Test
    public void removeWithoutBlockIsNoop() {
        assertEquals("export A=1\n", NeonPrompt.withoutBlock("export A=1\n"));
    }
}
