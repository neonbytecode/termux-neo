package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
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
    public void formatsSnippetsWithoutChangingRunSemantics() {
        List<PaletteSources.Snippet> input = Arrays.asList(
            new PaletteSources.Snippet("update", "pkg update", true),
            new PaletteSources.Snippet("ssh home", "ssh host", false),
            new PaletteSources.Snippet("bad:name", "ignored", true));
        String formatted = PaletteSources.formatSnippets(input);
        assertEquals("# Termux Neo snippets\nupdate: pkg update\nssh home:: ssh host\n", formatted);
        List<PaletteSources.Snippet> roundTrip = PaletteSources.parseSnippets(formatted);
        assertEquals(2, roundTrip.size());
        assertTrue(roundTrip.get(0).run);
        assertFalse(roundTrip.get(1).run);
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

    @Test
    public void readTailReturnsTheLastBytesOnly() throws Exception {
        File file = File.createTempFile("palette-read-tail", ".txt");
        try {
            write(file, "0123456789");
            assertEquals("0123456789", PaletteSources.readTail(file, 100));
            assertEquals("23456789", PaletteSources.readTail(file, 8));
            assertEquals("89", PaletteSources.readTail(file, 2));
        } finally {
            file.delete();
        }
    }

    @Test
    public void readTailHandlesMissingEmptyAndUnreadableFiles() throws Exception {
        File missing = new File(System.getProperty("java.io.tmpdir"), "palette-read-tail-absent");
        missing.delete();
        assertEquals("", PaletteSources.readTail(missing, 100));
        assertEquals("", PaletteSources.readTail(null, 100));

        File empty = File.createTempFile("palette-read-tail-empty", ".txt");
        try {
            assertEquals("", PaletteSources.readTail(empty, 100));
        } finally {
            empty.delete();
        }

        // A cap of zero or less reads nothing rather than failing.
        File file = File.createTempFile("palette-read-tail-cap", ".txt");
        try {
            write(file, "content");
            assertEquals("", PaletteSources.readTail(file, 0));
            assertEquals("", PaletteSources.readTail(file, -1));
        } finally {
            file.delete();
        }
    }

    /** A large file must not be read whole: the tail is all that is ever needed. */
    @Test
    public void readTailOfLargeFileKeepsOnlyTheTail() throws Exception {
        File file = File.createTempFile("palette-read-tail-large", ".txt");
        try {
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < 200_000; i++) builder.append('x');
            write(file, builder + "TAIL");
            assertEquals("TAIL", PaletteSources.readTail(file, 4));
        } finally {
            file.delete();
        }
    }

    private static void write(File file, String content) throws IOException {
        try (java.io.OutputStream out = new java.io.FileOutputStream(file)) {
            out.write(content.getBytes(StandardCharsets.UTF_8));
        }
    }
}
