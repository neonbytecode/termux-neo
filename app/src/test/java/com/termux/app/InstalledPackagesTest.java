package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The package list is parsed from a file this app does not control, so the parser has to survive
 * the shapes that file actually takes: wrapped descriptions, absent fields, records left half
 * removed, and the occasional stray line.
 */
public class InstalledPackagesTest {

    /** A trimmed copy of a real record from the device, continuation lines and all. */
    private static final String REAL_RECORD =
        "Package: jq\n"
            + "Architecture: aarch64\n"
            + "Installed-Size: 924\n"
            + "Maintainer: @termux\n"
            + "Version: 1.7.1-2\n"
            + "Homepage: https://github.com/jqlang/jq\n"
            + "Description: jq is a lightweight and flexible command-line JSON processor\n"
            + " It can be used to filter, slice, and transform structured data.\n"
            + "Status: install ok installed\n";

    @Test
    public void parsesARealRecord() {
        List<InstalledPackages.Entry> entries = InstalledPackages.parse(REAL_RECORD);
        assertEquals(1, entries.size());
        InstalledPackages.Entry jq = entries.get(0);
        assertEquals("jq", jq.name);
        assertEquals("1.7.1-2", jq.version);
        assertEquals("aarch64", jq.architecture);
        assertEquals(924, jq.installedSizeKb);
        assertTrue(jq.essential == false);
    }

    @Test
    public void joinsWrappedDescriptionLines() {
        // dpkg wraps long descriptions onto lines that start with a space. Treating those as
        // separate records would lose most of the description and break the search.
        List<InstalledPackages.Entry> entries = InstalledPackages.parse(REAL_RECORD);
        String description = entries.get(0).description;
        assertTrue(description.contains("lightweight and flexible"));
        assertTrue("the wrapped line should be kept: " + description,
            description.contains("filter, slice, and transform"));
    }

    @Test
    public void handlesCarriageReturns() {
        List<InstalledPackages.Entry> entries = InstalledPackages.parse(REAL_RECORD.replace("\n", "\r\n"));
        assertEquals(1, entries.size());
        assertEquals("jq", entries.get(0).name);
    }

    @Test
    public void skipsRecordsThatAreNotFullyInstalled() {
        // "deinstall ok config-files" is a package whose binaries are gone but whose config remains.
        // Offering to remove it would be a lie, so it is not listed as installed.
        String text = "Package: ghost\n"
            + "Version: 1.0\n"
            + "Status: deinstall ok config-files\n"
            + "\n"
            + "Package: real\n"
            + "Version: 2.0\n"
            + "Status: install ok installed\n";
        List<InstalledPackages.Entry> entries = InstalledPackages.parse(text);
        assertEquals(1, entries.size());
        assertEquals("real", entries.get(0).name);
    }

    @Test
    public void treatsAMissingStatusFieldAsInstalled() {
        // Some minimal databases omit Status; the record is still a real package.
        List<InstalledPackages.Entry> entries = InstalledPackages.parse("Package: bare\nVersion: 1\n");
        assertEquals(1, entries.size());
    }

    @Test
    public void readsEssentialAndDefaultsTheRest() {
        String text = "Package: base-files\n"
            + "Status: install ok installed\n"
            + "Essential: yes\n";
        InstalledPackages.Entry entry = InstalledPackages.parse(text).get(0);
        assertTrue(entry.essential);
        assertEquals("", entry.description);
        assertEquals(0, entry.installedSizeKb);
        assertTrue(entry.isInstalled());
    }

    @Test
    public void survivesAMalformedInstalledSize() {
        String text = "Package: odd\nInstalled-Size: not-a-number\nStatus: install ok installed\n";
        assertEquals(0, InstalledPackages.parse(text).get(0).installedSizeKb);
    }

    @Test
    public void ignoresStrayLinesAndNamelessRecords() {
        String text = "this is not a field\n"
            + "Version: 1.0\n"
            + "Status: install ok installed\n"
            + "\n"
            + "\n"
            + "Package: good\nVersion: 2.0\nStatus: install ok installed\n";
        List<InstalledPackages.Entry> entries = InstalledPackages.parse(text);
        assertEquals(1, entries.size());
        assertEquals("good", entries.get(0).name);
    }

    @Test
    public void handlesEmptyAndNullInput() {
        assertTrue(InstalledPackages.parse(null).isEmpty());
        assertTrue(InstalledPackages.parse("").isEmpty());
        assertTrue(InstalledPackages.parse("\n\n\n").isEmpty());
    }

    @Test
    public void keepsTheLastRecordWhenTheFileDoesNotEndWithABlankLine() {
        String text = "Package: a\nStatus: install ok installed\n\nPackage: b\nStatus: install ok installed\n";
        assertEquals(2, InstalledPackages.parse(text).size());
    }

    @Test
    public void findsAndReportsInstalledState() {
        List<InstalledPackages.Entry> entries = InstalledPackages.parse(
            "Package: jq\nStatus: install ok installed\n\nPackage: git\nStatus: install ok installed\n");
        assertTrue(InstalledPackages.isInstalled(entries, "jq"));
        assertFalse(InstalledPackages.isInstalled(entries, "python"));
        assertFalse(InstalledPackages.isInstalled(entries, null));
    }

    @Test
    public void ranksAnExactNameFirst() {
        // Typing "git" should offer git itself, not every package whose description mentions git.
        List<InstalledPackages.Entry> entries = InstalledPackages.parse(
            "Package: git-lfs\nDescription: Git large file storage\nStatus: install ok installed\n\n"
                + "Package: git\nDescription: Distributed version control\nStatus: install ok installed\n\n"
                + "Package: pygit\nDescription: A git clone\nStatus: install ok installed\n");
        List<InstalledPackages.Entry> results = InstalledPackages.search(entries, "git");
        assertEquals("git", results.get(0).name);
        assertEquals("git-lfs", results.get(1).name);
    }

    @Test
    public void matchesTheDescriptionWhenTheNameDoesNotMatch() {
        List<InstalledPackages.Entry> entries = InstalledPackages.parse(
            "Package: ca-certificates\nDescription: Common CA certificates\nStatus: install ok installed\n");
        assertEquals(1, InstalledPackages.search(entries, "certificates").size());
        assertTrue(InstalledPackages.search(entries, "zzz").isEmpty());
    }

    @Test
    public void searchIsCaseInsensitiveAndTrimmed() {
        List<InstalledPackages.Entry> entries = InstalledPackages.parse(
            "Package: Nano\nStatus: install ok installed\n");
        assertEquals(1, InstalledPackages.search(entries, "  NANO ").size());
    }

    @Test
    public void anEmptyQueryReturnsEverything() {
        List<InstalledPackages.Entry> entries = InstalledPackages.parse(REAL_RECORD);
        assertEquals(1, InstalledPackages.search(entries, "").size());
        assertEquals(1, InstalledPackages.search(entries, null).size());
    }

    @Test
    public void subtitleNeverLeavesABlankRow() {
        InstalledPackages.Entry bare = InstalledPackages.parse("Package: x\nStatus: install ok installed\n").get(0);
        assertEquals("", bare.subtitle());
        InstalledPackages.Entry full = InstalledPackages.parse(REAL_RECORD).get(0);
        assertTrue(full.subtitle().contains("1.7.1-2"));
    }

    @Test
    public void formatsLargeSizesInMegabytes() {
        String text = "Package: big\nInstalled-Size: 4096\nStatus: install ok installed\n";
        assertTrue(InstalledPackages.parse(text).get(0).subtitle().contains("4 MB"));
    }

    @Test
    public void omitsSuggestionsThatAreAlreadyInstalled() {
        // Offering to install something already present is the kind of small wrongness that makes a
        // manager untrustworthy, so installed candidates are filtered out.
        List<InstalledPackages.Entry> installed = InstalledPackages.parse(
            "Package: jq\nStatus: install ok installed\n");
        List<InstalledPackages.Candidate> candidates = Arrays.asList(
            new InstalledPackages.Candidate("jq", "JSON query", "JSON processor", false),
            new InstalledPackages.Candidate("sd", "Search and replace", "Find and replace", false));
        List<InstalledPackages.Candidate> out = InstalledPackages.suggestions(candidates, installed, "");
        assertEquals(1, out.size());
        assertEquals("sd", out.get(0).name);
    }

    @Test
    public void matchesSuggestionsOnNameLabelOrDescription() {
        List<InstalledPackages.Candidate> candidates = Arrays.asList(
            new InstalledPackages.Candidate("openssh", "SSH and SCP", "Remote login", false),
            new InstalledPackages.Candidate("htop", "System monitor", "Process viewer", false));
        assertEquals(1, InstalledPackages.suggestions(candidates, new ArrayList<>(), "openssh").size());
        assertEquals(1, InstalledPackages.suggestions(candidates, new ArrayList<>(), "ssh").size());
        assertEquals(1, InstalledPackages.suggestions(candidates, new ArrayList<>(), "process").size());
        assertTrue(InstalledPackages.suggestions(candidates, new ArrayList<>(), "zzz").isEmpty());
    }

    @Test
    public void sortsByNameAndTotalsSize() {
        List<InstalledPackages.Entry> entries = InstalledPackages.parse(
            "Package: zsh\nInstalled-Size: 100\nStatus: install ok installed\n\n"
                + "Package: awk\nInstalled-Size: 50\nStatus: install ok installed\n");
        List<InstalledPackages.Entry> sorted = InstalledPackages.sorted(entries);
        assertEquals("awk", sorted.get(0).name);
        assertEquals(150, InstalledPackages.totalSizeKb(entries));
    }
}
