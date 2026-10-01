package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class PaletteSourcesTest {

    @Test
    public void parsesRunAndTypeOnlySnippets() {
        List<PaletteSources.Snippet> snippets = PaletteSources.parseSnippets(
            "# my snippets\n\nupdate: pkg update && pkg upgrade\nssh home:: ssh me@host:22\n  spaced  :  ls -la  \n");
        assertEquals(3, snippets.size());
        assertEquals("update", snippets.get(0).name);
        assertEquals("pkg update && pkg upgrade", snippets.get(0).command);
        assertTrue(snippets.get(0).run);
        assertEquals("ssh home", snippets.get(1).name);
        assertEquals("ssh me@host:22", snippets.get(1).command);
        assertFalse(snippets.get(1).run);
        assertEquals("spaced", snippets.get(2).name);
        assertEquals("ls -la", snippets.get(2).command);
    }

    @Test
    public void ignoresMalformedSnippetLines() {
        assertEquals(0, PaletteSources.parseSnippets("no colon here\n: missing name\nmissing command:\nname::\n").size());
        assertEquals(0, PaletteSources.parseSnippets(null).size());
        assertEquals(0, PaletteSources.parseSnippets("").size());
    }

    @Test
    public void historyIsNewestFirstAndUnique() {
        List<String> history = PaletteSources.parseHistory("ls\ncd /tmp\ngit status\ncd /tmp\nls -la\n", 10);
        assertEquals(Arrays.asList("ls -la", "cd /tmp", "git status", "ls"), history);
    }

    @Test
    public void historySkipsTimestampsAndNoise() {
        List<String> history = PaletteSources.parseHistory("#1700000000\nls -la\n#1700000001\n\nx\n  pwd  \n", 10);
        assertEquals(Arrays.asList("pwd", "ls -la"), history);
    }

    @Test
    public void historyRespectsLimit() {
        StringBuilder content = new StringBuilder();
        for (int i = 0; i < 50; i++) content.append("cmd").append(i).append('\n');
        List<String> history = PaletteSources.parseHistory(content.toString(), 5);
        assertEquals(5, history.size());
        assertEquals("cmd49", history.get(0));
    }
}
