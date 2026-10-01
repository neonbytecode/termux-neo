package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ProotDistroTest {

    private static ShellAction find(List<ShellAction> items, String title) {
        for (ShellAction item : items) if (item.title.equals(title)) return item;
        throw new AssertionError("missing: " + title);
    }

    @Test
    public void notInstalledOffersInstallAndStoragePreflight() {
        List<ShellAction> items = ProotDistro.items(false, Collections.<String>emptySet());
        assertEquals(2, items.size());
        assertEquals("pkg install -y proot-distro", items.get(0).command);
        assertFalse(items.get(0).enter);
        assertEquals("df -h \"$PREFIX\"", items.get(1).command);
        assertTrue(items.get(1).enter);
    }

    @Test
    public void offersInstallForEveryCatalogDistroWhenNoneAreInstalled() {
        List<ShellAction> items = ProotDistro.items(true, Collections.<String>emptySet());
        for (DistroCatalog.Distro distro : DistroCatalog.all()) {
            ShellAction install = find(items, "Proot-Distro: Install " + distro.label);
            assertEquals("proot-distro install " + distro.image + " --name " + distro.name, install.command);
            assertTrue("catalog entries stay out of the default list", install.catalog);
        }
    }

    @Test
    public void installedDistrosGetALoginInsteadOfAnInstall() {
        Set<String> installed = new HashSet<>();
        installed.add("ubuntu");
        List<ShellAction> items = ProotDistro.items(true, installed);
        assertEquals("proot-distro login ubuntu", find(items, "Proot-Distro: Log in to Ubuntu 24.04").command);
        for (ShellAction item : items) {
            assertFalse(item.title, item.title.equals("Proot-Distro: Install Ubuntu 24.04"));
        }
        // The others are still offered for installation.
        find(items, "Proot-Distro: Install Debian 12");
    }

    @Test
    public void everythingThatChangesStateIsOnlyTyped() {
        String[] mustBeReviewed = {"pkg ", "proot-distro install", "proot-distro login", "proot-distro run",
            "proot-distro kill", "proot-distro remove",
            "proot-distro reset", "proot-distro rename", "proot-distro backup", "proot-distro restore",
            "proot-distro build", "proot-distro sync", "proot-distro push", "proot-distro clear-cache",
            "proot-distro search"};
        for (ShellAction item : ProotDistro.items(true, Collections.<String>emptySet())) {
            for (String prefix : mustBeReviewed) {
                if (item.command.startsWith(prefix)) assertFalse(item.title + " must only be typed", item.enter);
            }
        }
    }

    @Test
    public void readOnlyCommandsRunImmediately() {
        List<ShellAction> items = ProotDistro.items(true, Collections.<String>emptySet());
        assertTrue(find(items, "Proot-Distro: List installed distros").enter);
        assertTrue(find(items, "Proot-Distro: Show running sessions").enter);
        assertTrue(find(items, "Proot-Distro: List cached images").enter);
        assertTrue(find(items, "Proot-Distro: Help").enter);
        assertTrue(find(items, "Proot-Distro: Preflight available storage").enter);
    }

    @Test
    public void titlesAreUniqueAndOpenEndedCommandsEndWithASpace() {
        Set<String> seen = new HashSet<>();
        for (ShellAction item : ProotDistro.items(true, Collections.<String>emptySet())) {
            assertTrue("duplicate " + item.title, seen.add(item.title));
            if (item.title.endsWith("…")) assertTrue(item.title, item.command.endsWith(" "));
        }
    }
}
