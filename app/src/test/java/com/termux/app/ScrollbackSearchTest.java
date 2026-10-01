package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ScrollbackSearchTest {
    @Test public void searchIsCaseInsensitiveAndCountsLines() {
        ScrollbackSearch.Result result = new ScrollbackSearch.Index("Alpha\nbeta\nALPHABET").search("alpha");
        assertEquals(2, result.matches);
        assertTrue(result.text.contains("Alpha"));
        assertTrue(result.text.contains("ALPHABET"));
        assertFalse(result.text.contains("beta\n"));
    }

    @Test public void emptyQueryReturnsTranscript() {
        ScrollbackSearch.Result result = new ScrollbackSearch.Index("one\ntwo").search("");
        assertEquals(0, result.matches);
        assertEquals("one\ntwo\n", result.text);
    }

    @Test public void largeResultsAreBounded() {
        StringBuilder transcript = new StringBuilder();
        for (int i = 0; i < ScrollbackSearch.MAX_MATCHES + 20; i++) transcript.append("match ").append(i).append('\n');
        ScrollbackSearch.Result result = new ScrollbackSearch.Index(transcript.toString()).search("match");
        assertEquals(ScrollbackSearch.MAX_MATCHES, result.matches);
        assertTrue(result.truncated);
        assertTrue(result.text.contains("Results limited"));
    }
}
