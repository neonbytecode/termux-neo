package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The palette used to sort commands into groups by matching on their titles, with everything
 * unmatched falling into "terminal". A renamed command or a new one with an unexpected title would
 * land in the wrong group, or in a group that has no header at all, and only search would reach it.
 * Categories are now declared per command and these tests pin the parts that used to fail quietly.
 */
public class PaletteCategoryTest {

    @Test
    public void everyGroupHasATitle() {
        for (PaletteCategory category : PaletteCategory.all()) assertNotNull(category.title);
    }

    @Test
    public void groupKeysAreUnique() {
        Set<String> keys = new HashSet<>();
        for (PaletteCategory category : PaletteCategory.all())
            assertTrue("duplicate key " + category.key, keys.add(category.key));
    }

    @Test
    public void everyDeclaredKeyResolvesToItsOwnTitle() {
        for (PaletteCategory category : PaletteCategory.all())
            assertEquals(category.title, PaletteCategory.titleOf(category.key));
    }

    @Test
    public void anUnknownKeyHasNoHeaderSoItCannotBeOpened() {
        assertNull(PaletteCategory.titleOf("not-a-group"));
        assertTrue(!PaletteCategory.isKnown("not-a-group"));
    }

    @Test
    public void theFiveNewGroupsAreDeclared() {
        // Clipboard, storage, dev, network and power were added after the original nine.
        assertEquals("Clipboard & text", PaletteCategory.titleOf(PaletteCategory.CLIPBOARD));
        assertEquals("Files & storage", PaletteCategory.titleOf(PaletteCategory.STORAGE));
        assertEquals("Dev & git", PaletteCategory.titleOf(PaletteCategory.DEVELOP));
        assertEquals("Network & web", PaletteCategory.titleOf(PaletteCategory.NETWORK));
        assertEquals("Power & battery", PaletteCategory.titleOf(PaletteCategory.POWER));
    }

    @Test
    public void everyGroupIsPresentInDeclarationOrder() {
        List<PaletteCategory> all = PaletteCategory.all();
        assertEquals(25, all.size());
        assertEquals(PaletteCategory.SESSIONS, all.get(0).key);
        assertEquals(PaletteCategory.APP, all.get(all.size() - 1).key);
    }

    @Test
    public void theFiveNewerGroupsAreDeclared() {
        assertEquals("Text & data tools", PaletteCategory.titleOf(PaletteCategory.TEXT));
        assertEquals("Remote & file transfer", PaletteCategory.titleOf(PaletteCategory.REMOTE));
        assertEquals("Termux:API device", PaletteCategory.titleOf(PaletteCategory.API));
        assertEquals("Automation & scheduling", PaletteCategory.titleOf(PaletteCategory.AUTOMATION));
        assertEquals("Packages & maintenance", PaletteCategory.titleOf(PaletteCategory.MAINTENANCE));
    }

    @Test
    public void aCommandInAnUndeclaredGroupIsRejected() {
        // This is the failure the old title-matching fallback used to hide.
        try {
            CommandPalette.requireDeclaredGroups(java.util.Collections.singletonList("Take a nap -> nap"));
            org.junit.Assert.fail("expected an undeclared group to be rejected");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("undeclared palette groups"));
        }
    }

    @Test
    public void anEmptyGroupListIsAccepted() {
        CommandPalette.requireDeclaredGroups(java.util.Collections.<String>emptyList());
    }
}
