package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ChrootDistroTest {

    @Test
    public void notInstalledOffersInstallRootAndStorageChecks() {
        List<ShellAction> items = ChrootDistro.items(false);
        assertEquals(3, items.size());
        assertTrue(items.get(0).command.contains("python -m pip install chroot-distro"));
        assertEquals("su -c id", items.get(1).command);
        assertEquals("df -h \"$PREFIX\"", items.get(2).command);
        assertTrue(items.get(2).enter);
    }

    @Test
    public void installedDoesNotOfferToInstallAgain() {
        for (ShellAction item : ChrootDistro.items(true)) {
            assertFalse(item.title, item.command.startsWith("pkg install"));
        }
    }

    @Test
    public void everyItemIsNamedAndHasACommand() {
        for (boolean installed : new boolean[]{false, true}) {
            Set<String> titles = new HashSet<>();
            for (ShellAction item : ChrootDistro.items(installed)) {
                assertTrue(item.title.startsWith("Chroot-Distro: "));
                assertFalse(item.command.trim().isEmpty());
                assertTrue("duplicate title " + item.title, titles.add(item.title));
            }
        }
    }

    @Test
    public void rootLevelAndInstallingCommandsAreNeverAutoRun() {
        String[] mustBeReviewed = {"pkg ", "pip ", "chroot-distro install", "chroot-distro login",
            "chroot-distro run", "chroot-distro remove", "chroot-distro backup", "chroot-distro restore",
            "chroot-distro diff", "chroot-distro build", "chroot-distro setup", "chroot-distro search"};
        for (boolean installed : new boolean[]{false, true}) {
            for (ShellAction item : ChrootDistro.items(installed)) {
                for (String prefix : mustBeReviewed) {
                    if (item.command.startsWith(prefix)) {
                        assertFalse(item.title + " must only be typed", item.enter);
                    }
                }
            }
        }
    }

    @Test
    public void openEndedCommandsEndWithASpaceForTheArgument() {
        for (ShellAction item : ChrootDistro.items(true)) {
            if (item.title.endsWith("…")) {
                assertTrue(item.title, item.command.endsWith(" "));
            }
        }
    }

    @Test
    public void hintSaysWhetherItRuns() {
        assertEquals("runs", ChrootDistro.items(true).get(0).hint());
        assertEquals("types it", ChrootDistro.items(true).get(1).hint());
    }
}
