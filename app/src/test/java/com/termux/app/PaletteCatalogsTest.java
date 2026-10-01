package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
        "ssh-copy-id", "scp", "rsync", "ssh ", "sftp", "netcat-openbsd", "proot-distro clear-cache",
        "termux-wake-unlock", "logcat -c",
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
    public void termuxApiEntriesUseCommandsThatExist() {
        // The binaries termux-api installs, read from the repository Contents index. Every entry
        // must start with one of these or with one of the few commands from elsewhere. An earlier
        // version offered termux-screenshot, termux-tts, termux-keep-screen-on,
        // termux-lock-scheduler, termux-nfc-info, termux-usb-devices and termux-media-scanner, none
        // of which any package provides, so each was a palette entry that could only fail.
        Set<String> provided = new HashSet<>(Arrays.asList(
            "termux-api-start", "termux-api-stop", "termux-audio-info", "termux-battery-status",
            "termux-brightness", "termux-call-log", "termux-camera-info", "termux-camera-photo",
            "termux-clipboard-get", "termux-clipboard-set", "termux-contact-list", "termux-dialog",
            "termux-download", "termux-fingerprint", "termux-infrared-frequencies",
            "termux-infrared-transmit", "termux-job-scheduler", "termux-keystore", "termux-location",
            "termux-media-player", "termux-media-scan", "termux-microphone-record", "termux-nfc",
            "termux-notification", "termux-notification-channel", "termux-notification-list",
            "termux-notification-remove", "termux-saf-create", "termux-saf-dirs", "termux-saf-ls",
            "termux-saf-managedir", "termux-saf-mkdir", "termux-saf-read", "termux-saf-rm",
            "termux-saf-stat", "termux-saf-write", "termux-sensor", "termux-share", "termux-sms-inbox",
            "termux-sms-list", "termux-sms-send", "termux-speech-to-text", "termux-storage-get",
            "termux-telephony-call", "termux-telephony-cellinfo", "termux-telephony-deviceinfo",
            "termux-toast", "termux-torch", "termux-tts-engines", "termux-tts-speak", "termux-usb",
            "termux-vibrate", "termux-volume", "termux-wallpaper", "termux-wifi-connectioninfo",
            "termux-wifi-enable", "termux-wifi-scaninfo"));
        Set<String> foreign = new HashSet<>(Arrays.asList(
            "pkg", "xdg-open", "ls", "termux-open", "termux-wake-lock"));
        for (ShellAction item : TermuxApiCatalog.items(true, true)) {
            String token = item.command.trim().split("\\s+")[0];
            assertTrue("no package provides " + token + ", from: " + item.command,
                provided.contains(token) || foreign.contains(token));
        }
    }

    @Test
    public void netcatIsInvokedByTheNameTermuxInstalls() {
        // There is no nc binary, so these entries have to say netcat-openbsd.
        boolean checked = false;
        for (ShellAction item : RemoteCatalog.items()) {
            if (!item.command.contains("netcat")) continue;
            checked = true;
            assertTrue("netcat entries must call netcat-openbsd: " + item.command,
                item.command.startsWith("netcat-openbsd "));
        }
        assertTrue("expected netcat entries to check", checked);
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
