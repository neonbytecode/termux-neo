package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The manager offers to install packages the launcher knows about. The rule that matters is that it
 * only offers things a real Termux repository carries, because a suggestion that fails to install is
 * worse than no suggestion.
 */
public class PackageSuggestionsTest {

    @Test
    public void producesOneCandidatePerAvailablePackage() {
        List<InstalledPackages.Candidate> candidates = PackageSuggestions.candidates();
        Set<String> packageNames = new HashSet<>();
        for (InstalledPackages.Candidate candidate : candidates) {
            assertFalse(candidate.name.isEmpty());
            assertFalse(candidate.label.isEmpty());
            assertTrue("duplicate package suggestion: " + candidate.name, packageNames.add(candidate.name));
        }
        assertFalse("pip-installed chroot-distro is not an apt package", packageNames.contains("chroot-distro"));
    }

    @Test
    public void descriptionsLeadWithWhatThePackageProvides() {
        assertEquals("Provides jq", PackageSuggestions.describe(Arrays.asList("jq")));
        assertEquals("Provides ssh and scp", PackageSuggestions.describe(Arrays.asList("ssh", "scp")));
        assertEquals("Provides a, b and c",
            PackageSuggestions.describe(Arrays.asList("a", "b", "c")));
        assertEquals("", PackageSuggestions.describe(null));
        assertEquals("", PackageSuggestions.describe(new java.util.ArrayList<String>()));
    }

    @Test
    public void onlyThePackagesAPrefixCannotDoWithoutAreEssential() {
        // "Essential" has to stay rare to mean anything, so it is an explicit list.
        assertTrue(PackageSuggestions.isEssential("base-files"));
        assertTrue(PackageSuggestions.isEssential("bash"));
        assertFalse(PackageSuggestions.isEssential("jq"));
        assertFalse(PackageSuggestions.isEssential("htop"));
    }

    @Test
    public void suggestedPackagesAreRealTermuxRepositoryNames() {
        // Names that do not exist in the Termux repo produce a failed install every time.
        Set<String> notInRepo = new HashSet<>(Arrays.asList(
            "ssh-tools", "scp-tools", "htop-tools", "json-tools", "p7zip", "node", "python3",
            "clang-tools", "ffmpeg-tools", "chroot-distro", "termux-tools-extra"));
        for (InstalledPackages.Candidate candidate : PackageSuggestions.candidates()) {
            assertFalse("not a Termux package name: " + candidate.name,
                notInRepo.contains(candidate.name));
        }
    }

    @Test
    public void everyLookupCommandResolvesBackToItsOwnPackage() {
        // The launcher uses this to explain "you typed rg but never installed it". If a tool's
        // command does not map back, that explanation silently stops working.
        for (PackageManagerCatalog.PackageTool tool : PackageManagerCatalog.tools()) {
            for (String command : tool.commands) {
                String resolved = PackageManagerCatalog.packageForCommand(command);
                assertTrue(command + " resolves to a package", resolved != null && !resolved.isEmpty());
            }
        }
    }

    @Test
    public void binutilsIsListedUnderTheNamesItActuallyInstalls() {
        // Read out of the binutils .deb rather than assumed. Termux prefixes these with a g to
        // stay clear of the system tools, and ships ld only as ld.bfd, so "objdump", "ar" and
        // "ld" are three names that do not exist here. The row shows this list to the user as
        // "Provides ...", so a wrong name is a wrong promise.
        String[] real = {"as", "gar", "gobjdump", "greadelf", "gnm", "gaddr2line", "gprof"};
        List<String> claimed = null;
        for (PackageManagerCatalog.PackageTool tool : PackageManagerCatalog.tools()) {
            if (tool.packageNames.equals("binutils")) claimed = tool.commands;
        }
        assertNotNull("binutils should be cataloged", claimed);
        assertEquals(Arrays.asList(real), claimed);
    }

    @Test
    public void theNamesPeopleTypeStillResolveEvenThoughTheBinariesAreRenamed() {
        // The catalog tells the truth about binary names, but someone who types "objdump" or "nc"
        // at the prompt should still be told which package to install. That is what the aliases
        // are for, and this is the behaviour they exist to protect.
        assertEquals("netcat-openbsd", PackageManagerCatalog.packageForCommand("nc"));
        assertEquals("netcat-openbsd", PackageManagerCatalog.packageForCommand("netcat"));
        assertEquals("binutils", PackageManagerCatalog.packageForCommand("objdump"));
        assertEquals("binutils", PackageManagerCatalog.packageForCommand("readelf"));
        assertEquals("binutils", PackageManagerCatalog.packageForCommand("ar"));
    }

    @Test
    public void anAliasNeverOverridesARealBinary() {
        // If a package genuinely installs the name, the catalog's own answer must win over the
        // convenience table, otherwise the alias would quietly misreport it.
        for (PackageManagerCatalog.PackageTool tool : PackageManagerCatalog.tools()) {
            for (String command : tool.commands) {
                assertEquals(tool.packageNames, PackageManagerCatalog.packageForCommand(command));
            }
        }
    }

    @Test
    public void netcatSuggestsTheBinaryThatIsActuallyInstalled() {
        for (PackageManagerCatalog.PackageTool tool : PackageManagerCatalog.tools()) {
            if (!tool.packageNames.equals("netcat-openbsd")) continue;
            assertTrue("netcat-openbsd installs netcat-openbsd, not nc",
                tool.commands.contains("netcat-openbsd"));
            assertFalse("there is no nc binary to suggest",
                tool.commands.contains("nc"));
        }
    }

    @Test
    public void nmapListsTheBinariesItsPackageShips() {
        // Read out of nmap_7.991_aarch64.deb. It brings nping and its own netcat, named
        // netcat-nmap. "ncat" is what nmap calls that binary on other systems, and it is not a
        // file in this package, so the row must not advertise it.
        String[] real = {"nmap", "nping", "netcat-nmap"};
        List<String> claimed = null;
        for (PackageManagerCatalog.PackageTool tool : PackageManagerCatalog.tools()) {
            if (tool.packageNames.equals("nmap")) claimed = tool.commands;
        }
        assertNotNull("nmap should be cataloged", claimed);
        assertEquals(Arrays.asList(real), claimed);
        assertFalse("nmap does not install a binary called ncat", claimed.contains("ncat"));
    }

    @Test
    public void netcatOpenbsdInstallsExactlyOneBinary() {
        // Verified against netcat-openbsd_1.238-1-2_aarch64.deb: it ships no nc and no ncat, which
        // is why both are handled as aliases rather than as real entries.
        for (PackageManagerCatalog.PackageTool tool : PackageManagerCatalog.tools()) {
            if (!tool.packageNames.equals("netcat-openbsd")) continue;
            assertEquals(Arrays.asList("netcat-openbsd"), tool.commands);
        }
        assertEquals("nmap", PackageManagerCatalog.packageForCommand("ncat"));
    }

    @Test
    public void packagesAndCommandsMatchWhatTheRepositoryReallyHas() {
        // All of this was read out of the repo index and the .deb files rather than recalled. A
        // catalog written from memory gets these wrong: p7zip was dropped for 7zip, and the rest
        // are commands that belong to a different package or to no package at all.
        Map<String, List<String>> commands = new HashMap<>();
        for (PackageManagerCatalog.PackageTool tool : PackageManagerCatalog.tools())
            commands.put(tool.packageNames, tool.commands);

        assertTrue("7zip is the archive package now", commands.containsKey("7zip"));
        assertTrue(commands.get("7zip").contains("7z"));
        assertFalse("p7zip was dropped and installing it fails", commands.containsKey("p7zip"));

        assertFalse("ping comes from termux-tools",
            commands.get("inetutils").contains("ping"));
        assertFalse("termux-open comes from termux-tools",
            commands.get("termux-api").contains("termux-open"));
        assertFalse("npm is a package of its own, not a command nodejs provides",
            commands.get("nodejs").contains("npm"));
        assertTrue("so npm is offered on its own", commands.containsKey("npm"));
        assertTrue(commands.get("npm").contains("npm"));
        assertFalse("chroot-distro is pip-installed",
            commands.containsKey("python") && commands.get("python").contains("chroot-distro"));
    }

    @Test
    public void aToolWithNoCommandsStillRendersItsInstallLine() {
        // The chroot-distro prerequisite has no command to its name, and its install line is
        // built from the label instead. It must still produce a usable entry rather than a blank.
        boolean found = false;
        for (ShellAction item : PackageManagerCatalog.items()) {
            if (!item.title.contains("chroot-distro")) continue;
            found = true;
            assertTrue("should install via pip: " + item.command,
                item.command.contains("pip install chroot-distro"));
        }
        assertTrue("the chroot-distro install entry disappeared", found);
    }
}
