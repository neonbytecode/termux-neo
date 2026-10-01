package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PaletteSearchTest {

    private static List<PaletteSearch.Entry> entries(String... titles) {
        List<PaletteSearch.Entry> list = new ArrayList<>();
        for (String title : titles) list.add(new PaletteSearch.Entry(title, title, false));
        return list;
    }

    private static List<String> titles(List<PaletteSearch.Entry> entries, List<Integer> order) {
        List<String> titles = new ArrayList<>();
        for (int index : order) titles.add(entries.get(index).title);
        return titles;
    }

    @Test
    public void nonSubsequenceDoesNotMatch() {
        assertEquals(-1, PaletteSearch.score("new session", "xyz"));
        assertEquals(-1, PaletteSearch.score("new session", "oi"));
    }

    @Test
    public void subsequenceMatches() {
        assertTrue(PaletteSearch.score("new session", "nsess") >= 0);
        assertTrue(PaletteSearch.score("toggle keyboard", "tk") >= 0);
    }

    @Test
    public void contiguousAndEarlierMatchesRankBetter() {
        assertTrue(PaletteSearch.score("new session", "ne") < PaletteSearch.score("rename session", "ne"));
        assertTrue(PaletteSearch.score("settings", "set") < PaletteSearch.score("reset terminal", "set"));
    }

    @Test
    public void wordStartMatchesRankBetterThanMidWord() {
        // The match is one character later in "foo bar" but starts a word, so it wins.
        assertTrue(PaletteSearch.score("foo bar", "b") < PaletteSearch.score("foob ar", "b"));
    }

    @Test
    public void wordPrefixBeatsEarlierMidWordRun() {
        // "th" is a prefix of "theme" but only appears inside "Switch", which starts earlier.
        List<PaletteSearch.Entry> list = entries("Switch to session [1]", "Change theme…");
        assertEquals("Change theme…", titles(list, PaletteSearch.search(list, "th", new HashMap<>())).get(0));
    }

    @Test
    public void emptyQueryShowsRecentFirstThenDefaultOrder() {
        List<PaletteSearch.Entry> list = entries("A", "B", "C", "D");
        Map<String, PaletteSearch.Usage> usage = new HashMap<>();
        usage.put("C", new PaletteSearch.Usage(1, 200));
        usage.put("B", new PaletteSearch.Usage(5, 100));
        assertEquals(Arrays.asList("C", "B", "A", "D"), titles(list, PaletteSearch.search(list, "", usage)));
    }

    @Test
    public void recentIsCapped() {
        List<PaletteSearch.Entry> list = entries("A", "B", "C", "D", "E", "F", "G");
        Map<String, PaletteSearch.Usage> usage = new HashMap<>();
        for (int i = 0; i < 7; i++) usage.put(list.get(i).id, new PaletteSearch.Usage(1, 100 + i));
        List<Integer> order = PaletteSearch.search(list, "", usage);
        assertEquals(7, order.size());
        assertEquals(Arrays.asList("G", "F", "E", "D"), titles(list, order).subList(0, PaletteSearch.MAX_RECENT));
        // The remaining entries keep their default order.
        assertEquals(Arrays.asList("A", "B", "C"), titles(list, order).subList(PaletteSearch.MAX_RECENT, 7));
    }

    @Test
    public void hiddenEntriesOnlyAppearWhenSearching() {
        List<PaletteSearch.Entry> list = new ArrayList<>();
        list.add(new PaletteSearch.Entry("a", "New session", false));
        list.add(new PaletteSearch.Entry("h", "$ git status", true));
        Map<String, PaletteSearch.Usage> usage = new HashMap<>();
        assertEquals(1, PaletteSearch.search(list, "", usage).size());
        assertEquals(1, PaletteSearch.search(list, "git", usage).size());
        assertFalse(PaletteSearch.search(list, "git", usage).contains(0));
    }

    @Test
    public void frequentlyUsedCommandsWinCloseCalls() {
        List<PaletteSearch.Entry> list = entries("Next session", "New session");
        Map<String, PaletteSearch.Usage> usage = new HashMap<>();
        // "ns" matches "New session" a little better, so it comes first without usage.
        assertEquals("New session", titles(list, PaletteSearch.search(list, "ns", usage)).get(0));
        usage.put("Next session", new PaletteSearch.Usage(5, 10));
        assertEquals("Next session", titles(list, PaletteSearch.search(list, "ns", usage)).get(0));
    }

    @Test
    public void usageBonusIsCapped() {
        List<PaletteSearch.Entry> list = entries("Zebra", "A very long unrelated zebra command");
        Map<String, PaletteSearch.Usage> usage = new HashMap<>();
        usage.put("A very long unrelated zebra command", new PaletteSearch.Usage(1000, 1));
        // A huge use count cannot lift a far worse match above an exact one.
        assertEquals("Zebra", titles(list, PaletteSearch.search(list, "zebra", usage)).get(0));
    }

    @Test
    public void aCommandCanBeFoundByTheBinaryItTypes() {
        List<PaletteSearch.Entry> list = new ArrayList<>();
        list.add(new PaletteSearch.Entry("a", "Build \u00b7 Binutils", true, "as gar gobjdump greadelf"));
        list.add(new PaletteSearch.Entry("b", "Git status", false, "git status"));
        assertEquals(Arrays.asList("Build \u00b7 Binutils"),
            titles(list, PaletteSearch.search(list, "gobjdump", new HashMap<>())));
    }

    @Test
    public void aTitleMatchOutranksAKeywordMatch() {
        List<PaletteSearch.Entry> list = new ArrayList<>();
        list.add(new PaletteSearch.Entry("a", "Run a script", false, "git status"));
        list.add(new PaletteSearch.Entry("b", "Git status", false, ""));
        assertEquals("Git status", titles(list, PaletteSearch.search(list, "git", new HashMap<>())).get(0));
    }

    @Test
    public void anUnbrokenRunBeatsAScatteredMatch() {
        List<PaletteSearch.Entry> list = entries("Show running processes", "Search scrollback");
        assertEquals("Search scrollback", titles(list, PaletteSearch.search(list, "scroll", new HashMap<>())).get(0));
    }

    @Test
    public void anExactTitleStillMatchesWhenItsScoreGoesNegative() {
        List<PaletteSearch.Entry> list = entries("Zebra");
        assertEquals(1, PaletteSearch.search(list, "zebra", new HashMap<>()).size());
    }
}
