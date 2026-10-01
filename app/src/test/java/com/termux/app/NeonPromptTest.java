package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class NeonPromptTest {

    private static String block(NeonPrompt.Shell shell) {
        return shell.block();
    }

    @Test
    public void installIsIdempotentForEveryShell() {
        for (NeonPrompt.Shell shell : NeonPrompt.Shell.values()) {
            String once = NeonPrompt.withBlock("alias ll='ls -l'\n", block(shell));
            assertEquals(shell.name(), once, NeonPrompt.withBlock(once, block(shell)));
            assertTrue(shell.name(), once.startsWith("alias ll='ls -l'\n"));
        }
    }

    @Test
    public void removeRestoresOriginalForEveryShell() {
        String original = "export FOO=1\nalias ll='ls -l'\n";
        for (NeonPrompt.Shell shell : NeonPrompt.Shell.values()) {
            assertEquals(shell.name(), original, NeonPrompt.withoutBlock(NeonPrompt.withBlock(original, block(shell))));
        }
    }

    @Test
    public void handlesEmptyAndMissingTrailingNewline() {
        String bash = block(NeonPrompt.Shell.BASH);
        assertEquals("", NeonPrompt.withoutBlock(NeonPrompt.withBlock("", bash)));
        String installed = NeonPrompt.withBlock("export A=1", bash);
        assertTrue(installed.contains("export A=1\n" + NeonPrompt.BEGIN));
        assertFalse(NeonPrompt.withoutBlock(installed).contains(NeonPrompt.BEGIN));
    }

    @Test
    public void removeWithoutBlockIsNoop() {
        assertEquals("export A=1\n", NeonPrompt.withoutBlock("export A=1\n"));
    }

    @Test
    public void everyBlockIsMarkedAndHasABanner() {
        for (NeonPrompt.Shell shell : NeonPrompt.Shell.values()) {
            String block = block(shell);
            assertTrue(shell.name(), block.startsWith(NeonPrompt.BEGIN + "\n"));
            assertTrue(shell.name(), block.endsWith(NeonPrompt.END + "\n"));
            assertTrue(shell.name(), block.contains("TERMUX NEO"));
            assertTrue(shell.name(), block.contains("\u276f"));
        }
    }

    @Test
    public void usesEachShellsOwnPromptSyntax() {
        assertTrue(block(NeonPrompt.Shell.BASH).contains("PS1='"));
        assertTrue(block(NeonPrompt.Shell.ZSH).contains("PROMPT='%F{cyan}%~%f"));
        String fish = block(NeonPrompt.Shell.FISH);
        assertTrue(fish.contains("function fish_prompt"));
        assertTrue(fish.contains("function fish_greeting"));
        // fish and zsh must not use bash-only prompt escapes.
        assertFalse(fish.contains("PS1"));
        assertFalse(block(NeonPrompt.Shell.ZSH).contains("\\["));
    }

    @Test
    public void usesAnsiPaletteColorsOnly() {
        // Named colors / 16-color codes follow the theme; truecolor (38;2) would not.
        for (NeonPrompt.Shell shell : NeonPrompt.Shell.values()) {
            assertFalse(shell.name(), block(shell).contains("38;2"));
        }
    }

    @Test
    public void optInPromptBlocksEmitShellIntegrationMarkers() {
        for (NeonPrompt.Shell shell : NeonPrompt.Shell.values()) {
            String block = block(shell);
            assertTrue(shell.name(), block.contains("133;A"));
            assertTrue(shell.name(), block.contains("133;B"));
            assertTrue(shell.name(), block.contains("133;D"));
        }
    }

    @Test
    public void blocksAreReplacedNotDuplicatedWhenReinstalled() {
        String existing = NeonPrompt.withBlock("export A=1\n", "# >>> termux-neo prompt >>>\nold\n# <<< termux-neo prompt <<<\n");
        String updated = NeonPrompt.withBlock(existing, block(NeonPrompt.Shell.ZSH));
        assertEquals(1, updated.split(NeonPrompt.BEGIN, -1).length - 1);
        assertFalse(updated.contains("\nold\n"));
    }
}
