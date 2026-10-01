package com.termux.app;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * The visible tab label and the spoken description are built from different strings on purpose:
 * the tab reads "1 shell" and TalkBack reads "Session 1, shell". Sharing one string made TalkBack
 * say "Session 1, 1 shell", because the ordinal was in both halves.
 */
public class SessionTabLabelTest {

    @Test
    public void theSpokenNameCarriesNoOrdinal() {
        assertEquals("shell", SessionTabs.name(null, null));
    }

    @Test
    public void aRenamedSessionIsSpokenByItsName() {
        assertEquals("build", SessionTabs.name("build", "some process title"));
    }

    @Test
    public void anEmptyNameFallsBackToTheTitle() {
        assertEquals("vim README.md", SessionTabs.name("", "vim README.md"));
        assertEquals("vim README.md", SessionTabs.name(null, "vim README.md"));
    }

    @Test
    public void bothBlankFallsBackToShell() {
        assertEquals("shell", SessionTabs.name("", ""));
        assertEquals("shell", SessionTabs.name(null, null));
    }

    @Test
    public void longNamesAreTruncatedWithAnEllipsis() {
        String spoken = SessionTabs.name("a-very-long-session-name-indeed", null);
        assertEquals(16, spoken.length());
        assertTrue(spoken.endsWith("…"));
    }

    @Test
    public void aNameExactlyAtTheLimitIsNotTruncated() {
        String exact = "1234567890123456";
        assertEquals(16, exact.length());
        assertEquals(exact, SessionTabs.name(exact, null));
    }

    @Test
    public void truncationKeepsTheVisibleLabelWithinBounds() {
        // label() is the ordinal plus a space plus name(), so a full-length name must not push the
        // tab wider than a narrow strip can show.
        String name = SessionTabs.name("a-very-long-session-name-indeed", null);
        assertTrue("ordinal + space + name is bounded", (2 + name.length()) <= 18);
    }
}
