package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

/**
 * The bulk palette catalogs are lists of shell commands, and the one property that matters across
 * all of them is that anything destructive or outward-facing is only ever typed, never run. A
 * palette entry that runs {@code rm -rf} or sends a text message the moment a finger lands on it is
 * a data-loss bug, so it is checked here rather than left to review.
 */
public class PaletteCatalogsTest {

    /** Commands that destroy data, change device-wide state, or reach another person. */
    private static final String[] MUST_BE_TYPED = {
        "rm -", "pkg uninstall", "pkg upgrade", "apt autoclean", "apt autoremove", "apt clean",
        "termux-sms-send", "termux-telephony-call", "termux-notification ", "termux-tts-speak",
        "termux-share", "termux-toast", "termux-camera-photo", "termux-wallpaper", "termux-torch",
        "termux-microphone-record", "pkill", "kill ", "sd ", "sed -i", "ssh-keygen -R", "ssh-keygen -t",
        "ssh-copy-id", "scp", "rsync", "ssh ", "sftp", "nc ", "proot-distro clear-cache",
        "termux-keep-screen-on stop", "termux-wake-unlock", "logcat -c",
    };

    /** True when any command containing {@code needle} is set to run on tap. */
    private static boolean isEntered(List<ShellAction> items, String needle) {
        for (ShellAction item : items)
            if (item.command.contains(needle) && item.enter) return true;
        return false;
    }

    private static void assertNothingDangerousRuns(List<ShellAction> items, String catalog) {
        for (ShellAction item : items) {
            for (String danger : MUST_BE_TYPED) {
                if (item.command.contains(danger)) {
                    assertFalse(catalog + ": '" + item.title + "' runs a command that should only be typed: "
                        + item.command, item.enter);
                }
            }
        }
    }

    @Test
    public void textToolsNeverRunAWrite() {
        assertNothingDangerousRuns(TextToolsCatalog.items(), "TextTools");
    }

    @Test
    public void remoteNeverRunsATransferOrKill() {
        assertNothingDangerousRuns(RemoteCatalog.items(), "Remote");
    }

    @Test
    public void automationNeverRunsAWrite() {
        assertNothingDangerousRuns(AutomationCatalog.items(), "Automation");
    }

    @Test
    public void maintenanceNeverRunsAnUpgradeOrClean() {
        assertNothingDangerousRuns(MaintenanceCatalog.items(), "Maintenance");
    }

    @Test
    public void termuxApiNeverRunsSomethingThatEmitsOrErases() {
        assertNothingDangerousRuns(TermuxApiCatalog.items(true, true), "Termux:API");
    }

    @Test
    public void everyCatalogIsSubstantial() {
        assertTrue(TextToolsCatalog.items().size() >= 30);
        assertTrue(RemoteCatalog.items().size() >= 15);
        assertTrue(AutomationCatalog.items().size() >= 20);
        // Package operations moved to PackageManagerCatalog, so what is left is environment and
        // cache checks. The threshold tracks that split rather than the old combined list.
        assertTrue(MaintenanceCatalog.items().size() >= 15);
        assertTrue(TermuxApiCatalog.items(true, true).size() >= 35);
    }

    @Test
    public void titlesAreUniqueWithinACatalog() {
        assertTitlesUnique(TextToolsCatalog.items(), "TextTools");
        assertTitlesUnique(RemoteCatalog.items(), "Remote");
        assertTitlesUnique(AutomationCatalog.items(), "Automation");
        assertTitlesUnique(MaintenanceCatalog.items(), "Maintenance");
        assertTitlesUnique(PackageManagerCatalog.items(), "PackageManager");
        assertTitlesUnique(TermuxApiCatalog.items(true, true), "Termux:API");
    }

    private static void assertTitlesUnique(List<ShellAction> items, String catalog) {
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (ShellAction item : items) {
            assertTrue(catalog + ": duplicate title '" + item.title + "'", seen.add(item.title));
        }
    }

    @Test
    public void commandsAreNeverBlank() {
        for (List<ShellAction> items : java.util.Arrays.asList(TextToolsCatalog.items(),
            RemoteCatalog.items(), AutomationCatalog.items(), MaintenanceCatalog.items(),
            TermuxApiCatalog.items(true, true), PackageManagerCatalog.items())) {
            for (ShellAction item : items) {
                assertNotNull(item.title);
                assertFalse("blank title in " + item.title, item.title.trim().isEmpty());
                assertNotNull(item.command);
                assertFalse("blank command for " + item.title, item.command.trim().isEmpty());
            }
        }
    }

    @Test
    public void theApiCatalogOffersTheInstallPathWhenThePackageIsMissing() {
        List<ShellAction> items = TermuxApiCatalog.items(false, false);
        assertEquals(2, items.size());
        assertTrue(items.get(0).command.contains("pkg install"));
        assertFalse("installing is a decision, not a reflex", items.get(0).enter);
    }

    @Test
    public void theApiCatalogSaysSoWhenTheCompanionAppIsMissing() {
        // The package alone is not enough: without the app every call fails at runtime.
        List<ShellAction> items = TermuxApiCatalog.items(true, false);
        boolean mentionsApp = false;
        for (ShellAction item : items) if (item.command.contains("termux-api")) mentionsApp = true;
        assertTrue("should point at the companion app", mentionsApp);
    }

    @Test
    public void theBulkCatalogsAreMarkedSearchOnly() {
        // A collapsed palette that listed 200 commands would defeat the grouping, so these are
        // marked catalog-only and appear when the user searches.
        assertTrue("TextTools", TextToolsCatalog.SEARCH_ONLY);
        assertTrue("Remote", RemoteCatalog.SEARCH_ONLY);
        assertTrue("Automation", AutomationCatalog.SEARCH_ONLY);
        assertTrue("Maintenance", MaintenanceCatalog.SEARCH_ONLY);
        assertFalse("a package install must never be one tap", isEntered(PackageManagerCatalog.items(),
            "pkg install"));
        assertTrue("Termux:API", TermuxApiCatalog.SEARCH_ONLY);
    }

    @Test
    public void theCronInstallNamesThePackageThatExists() {
        // The package is cronie. "pkg install cron" fails, which is exactly what a hard-coded
        // command string gets wrong, and it is checked here because the failure only shows up on
        // a device with no network fallback.
        int installs = 0;
        for (ShellAction item : AutomationCatalog.items()) {
            if (!item.command.startsWith("pkg install")) continue;
            installs++;
            assertTrue("install should name cronie: " + item.command,
                item.command.contains("cronie"));
        }
        assertTrue("expected the cron install entry", installs >= 1);
    }
}
