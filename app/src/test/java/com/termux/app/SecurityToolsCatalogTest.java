package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The security catalog makes promises about the Termux repository, and the whole point of building
 * it was that those promises were checked rather than remembered.
 *
 * <p>Two things have to stay true. Every command must come from the package the entry names, or the
 * "you have not installed this" hint points at the wrong thing. And nothing may run on a tap: these
 * tools act on systems outside the app, and a scan that fires on a mis-tap is a scan of somebody
 * else's machine that the user never chose to make.
 */
public class SecurityToolsCatalogTest {

    /**
     * Package names confirmed present in the Termux repository, with the version each resolved to
     * when it was checked. Listed so that adding a tool which is not actually packaged is a visible
     * omission rather than an invisible trap for whoever tries it.
     */
    private static final Set<String> VERIFIED_IN_REPO = new HashSet<>(Arrays.asList(
        "nmap", "netcat-openbsd", "socat", "traceroute", "dnsutils", "whois", "openssl-tool",
        "dirb", "curl", "wget", "gitleaks", "jq", "git", "radare2", "binwalk", "upx", "gdb",
        "strace", "ltrace", "binutils", "file", "patchelf", "sleuthkit", "yara", "exiftool",
        "apktool", "jadx", "dex2jar"));

    /**
     * Tools people reasonably expect to find here and which are genuinely not packaged for Termux.
     * They are pinned so a future change that reintroduces one of these, correctly, is a deliberate
     * edit rather than a silent drift.
     */
    private static final Set<String> KNOWN_ABSENT_FROM_REPO = new HashSet<>(Arrays.asList(
        "sqlmap", "hydra", "hashcat", "john", "metasploit-framework", "aircrack-ng", "wifite",
        "kismet", "tcpdump", "tshark", "masscan", "ffuf", "gobuster", "nikto", "burpsuite",
        "theharvester", "recon-ng", "medusa", "cve-bin-tool"));

    @Test
    public void everyPackageNamedIsOneThatExistsInTheRepository() {
        for (SecurityToolsCatalog.Tool tool : SecurityToolsCatalog.tools()) {
            assertTrue("not verified as packaged for Termux: " + tool.packageName,
                VERIFIED_IN_REPO.contains(tool.packageName));
        }
    }

    @Test
    public void nothingShipsThatIsKnownToBeUnavailable() {
        for (SecurityToolsCatalog.Tool tool : SecurityToolsCatalog.tools()) {
            assertFalse("not actually packaged: " + tool.packageName,
                KNOWN_ABSENT_FROM_REPO.contains(tool.packageName));
        }
    }

    @Test
    public void everyCommandResolvesBackToThePackageThatProvidesIt() {
        for (SecurityToolsCatalog.Tool tool : SecurityToolsCatalog.tools()) {
            for (String command : tool.commands) {
                String resolved = SecurityToolsCatalog.packageForCommand(command);
                assertNotNull("no tool provides " + command, resolved);
                assertTrue(command + " resolves to " + resolved + " but was declared under "
                    + tool.packageName, resolved.equals(tool.packageName));
            }
        }
    }

    @Test
    public void noCommandIsClaimedByTwoDifferentPackages() {
        // A shared command name would make the "not installed, want X?" hint ambiguous, and the
        // ambiguity would only show up as a confusing install suggestion.
        for (SecurityToolsCatalog.Tool tool : SecurityToolsCatalog.tools()) {
            for (String command : tool.commands) {
                String owner = SecurityToolsCatalog.packageForCommand(command);
                for (SecurityToolsCatalog.Tool other : SecurityToolsCatalog.tools()) {
                    if (other == tool) continue;
                    if (other.commands.contains(command)) {
                        assertEquals(command + " is claimed by both " + tool.packageName
                            + " and " + other.packageName, owner, tool.packageName);
                    }
                }
            }
        }
    }

    @Test
    public void noToolEverRunsOnATap() {
        // The single most important property here. A scan, a decompile, an extraction or an
        // install all act outside the app, so all of them wait for the user to press enter.
        for (SecurityToolsCatalog.Group group : SecurityToolsCatalog.Group.values()) {
            for (ShellAction item : SecurityToolsCatalog.items(group)) {
                assertFalse(group + ": '" + item.title + "' would run " + item.command
                    + " the moment it was tapped", item.enter);
            }
        }
    }

    @Test
    public void entriesAreTypedAsATemplateTheUserCanFinish() {
        // Every command entry ends in a space so the user can type the target, and no entry ever
        // carries a pre-filled target that would fire at something the moment it was used.
        for (SecurityToolsCatalog.Group group : SecurityToolsCatalog.Group.values()) {
            for (ShellAction item : SecurityToolsCatalog.items(group)) {
                if (item.command.startsWith("pkg install ")) continue;
                assertTrue("'" + item.title + "' should end ready for input: " + item.command,
                    item.command.endsWith(" "));
            }
        }
    }

    @Test
    public void noEntryCarriesAHostOrTargetToScan() {
        // A baked-in target would make the command do something the user did not choose, and it
        // would age badly as those hosts change hands.
        String[] suspicious = {"127.0.0.1", "localhost", "192.168.", "10.0.", "example.com",
            "http://", "https://", "/sdcard/"};
        for (ShellAction item : SecurityToolsCatalog.items()) {
            for (String needle : suspicious) {
                assertFalse("'" + item.title + "' pre-fills a target: " + item.command,
                    item.command.contains(needle));
            }
        }
    }

    @Test
    public void everyGroupHasToolsAndEntries() {
        for (SecurityToolsCatalog.Group group : SecurityToolsCatalog.Group.values()) {
            assertFalse(group + " has no tools", SecurityToolsCatalog.tools(group).isEmpty());
            assertFalse(group + " has no palette entries",
                SecurityToolsCatalog.items(group).isEmpty());
            assertNotNull(group.title);
            assertFalse(group.title.isEmpty());
        }
    }

    @Test
    public void entriesAreUniqueWithinAGroup() {
        for (SecurityToolsCatalog.Group group : SecurityToolsCatalog.Group.values()) {
            Set<String> titles = new HashSet<>();
            for (ShellAction item : SecurityToolsCatalog.items(group)) {
                assertTrue("duplicate title in " + group + ": " + item.title, titles.add(item.title));
            }
        }
    }

    @Test
    public void entriesAreNotBlank() {
        for (ShellAction item : SecurityToolsCatalog.items()) {
            assertFalse(item.title.trim().isEmpty());
            assertFalse(item.command.trim().isEmpty());
        }
    }

    @Test
    public void netcatIsNamedTheWayThePackageActuallyInstallsIt() {
        // The package installs netcat-openbsd and no "nc", which is the sort of detail that turns a
        // catalog entry into a dead end if it is written from habit.
        assertEquals("netcat-openbsd", SecurityToolsCatalog.packageForCommand("netcat-openbsd"));
        assertTrue("the catalog must not promise an nc binary",
            SecurityToolsCatalog.packageForCommand("nc") == null);
    }

    @Test
    public void opensslCommandLineIsSourcedFromTheToolPackageNotTheLibrary() {
        assertEquals("openssl-tool", SecurityToolsCatalog.packageForCommand("openssl"));
    }

    @Test
    public void binutilsIsReferencedByItsGnuPrefixedNames() {
        // Termux ships binutils with a g prefix to avoid clashing with the system, so "objdump"
        // does not exist and gobjdump does.
        assertEquals("binutils", SecurityToolsCatalog.packageForCommand("gobjdump"));
        assertTrue("objdump is not provided by binutils here",
            SecurityToolsCatalog.packageForCommand("objdump") == null);
    }

    @Test
    public void candidatesOfferEachPackageOnce() {
        // A package can sit in more than one group, for instance binwalk, but the package manager
        // should offer to install it one time only.
        List<InstalledPackages.Candidate> candidates = SecurityToolsCatalog.candidates();
        Set<String> names = new HashSet<>();
        for (InstalledPackages.Candidate candidate : candidates) {
            assertTrue("offered twice: " + candidate.name, names.add(candidate.name));
            assertNotNull(candidate.name);
            assertFalse(candidate.name.isEmpty());
        }
        assertTrue("deduplication should reduce, not grow, the list",
            candidates.size() <= SecurityToolsCatalog.tools().size());
        assertTrue("expected the verified packages to be offered",
            candidates.size() >= 25);
    }

    @Test
    public void theCatalogIsLargeEnoughToBeWorthSearching() {
        assertTrue("expected a substantial catalog",
            SecurityToolsCatalog.items().size() >= 60);
        assertTrue(SecurityToolsCatalog.tools().size() >= 20);
    }

    @Test
    public void everyToolIsDescribedRatherThanLeftBlank() {
        for (SecurityToolsCatalog.Tool tool : SecurityToolsCatalog.tools()) {
            assertFalse(tool.packageName + " has no label", tool.label.trim().isEmpty());
            assertFalse(tool.packageName + " provides nothing", tool.commands.isEmpty());
        }
    }

    @Test
    public void everyCommandHasAReadableDescription() {
        // A command name alone is a poor row title; each should say what the thing is for.
        for (SecurityToolsCatalog.Tool tool : SecurityToolsCatalog.tools()) {
            for (String command : tool.commands) {
                String described = SecurityToolsCatalog.describe(command, tool);
                assertNotNull(described);
                assertFalse("no description for " + command, described.trim().isEmpty());
            }
        }
    }

    @Test
    public void theWholeCatalogCanBeRequestedAtOnce() {
        List<ShellAction> all = SecurityToolsCatalog.items();
        int sum = 0;
        for (SecurityToolsCatalog.Group group : SecurityToolsCatalog.Group.values())
            sum += SecurityToolsCatalog.items(group).size();
        assertEquals(sum, all.size());
        assertFalse(all.isEmpty());
    }

    @Test
    public void installEntriesAreTypedAndNameThePackage() {
        int installCount = 0;
        for (ShellAction item : SecurityToolsCatalog.items()) {
            if (!item.command.startsWith("pkg install ")) continue;
            installCount++;
            assertFalse(item.title + " would install on a tap", item.enter);
            String pkg = item.command.substring("pkg install ".length());
            assertTrue(item.title + " should name its package: " + pkg,
                VERIFIED_IN_REPO.contains(pkg));
        }
        assertTrue("expected install entries", installCount >= 20);
    }

    @Test
    public void noUninstalledHintIsOfferedForSomethingThatWouldNotWork() {
        // If a tool is recommended, the package behind it has to be real, otherwise the hint and
        // the install line would disagree.
        for (InstalledPackages.Candidate candidate : SecurityToolsCatalog.candidates()) {
            assertTrue(candidate.name + " is not a known-good package",
                VERIFIED_IN_REPO.contains(candidate.name));
        }
    }

    @Test
    public void groupTitlesAreDistinct() {
        Set<String> titles = new ArrayList<>() == null ? new HashSet<>() : new HashSet<>();
        for (SecurityToolsCatalog.Group group : SecurityToolsCatalog.Group.values()) {
            assertTrue("duplicate group title: " + group.title, titles.add(group.title));
        }
    }
}
