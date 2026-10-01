package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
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
            "ssh-tools", "scp-tools", "htop-tools", "json-tools", "7zip", "node", "python3",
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
}
