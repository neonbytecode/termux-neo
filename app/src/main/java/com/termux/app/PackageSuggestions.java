package com.termux.app;

import java.util.ArrayList;
import java.util.List;

/**
 * Turns the launcher's curated tool list into install candidates for the package manager.
 *
 * <p>The mapping lives here rather than in {@link PackageManagerCatalog} so that the catalog keeps
 * one responsibility: naming the packages the launcher knows about. This class only reshapes them
 * for display.
 */
public final class PackageSuggestions {

    private PackageSuggestions() {}

    public static List<InstalledPackages.Candidate> candidates() {
        List<InstalledPackages.Candidate> out = new ArrayList<>();
        java.util.Set<String> seenPackages = new java.util.HashSet<>();
        for (PackageManagerCatalog.PackageTool tool : PackageManagerCatalog.tools()) {
            if (tool.packageNames == null || tool.packageNames.isEmpty()) continue;
            // chroot-distro is installed from pip, not the Termux apt repository. Its Python
            // prerequisite is already represented by the normal Python suggestion.
            if (tool.label.startsWith("Rooted chroot")) continue;
            if (!seenPackages.add(tool.packageNames)) continue;
            out.add(new InstalledPackages.Candidate(
                tool.packageNames,
                tool.label,
                describe(tool.commands),
                isEssential(tool.packageNames)));
        }
        // Security tooling is installable the same way, so offer it here too rather than making
        // someone go back to the palette to find it. Already-offered names are dropped.
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (InstalledPackages.Candidate candidate : out) seen.add(candidate.name);
        for (InstalledPackages.Candidate candidate : SecurityToolsCatalog.candidates()) {
            if (seen.add(candidate.name)) out.add(candidate);
        }
        return out;
    }

    /** The commands a package brings, which is the most useful thing to say about it. */
    static String describe(List<String> commands) {
        if (commands == null || commands.isEmpty()) return "";
        if (commands.size() == 1) return "Provides " + commands.get(0);
        StringBuilder sb = new StringBuilder("Provides ");
        for (int i = 0; i < commands.size(); i++) {
            if (i > 0) sb.append(i == commands.size() - 1 ? " and " : ", ");
            sb.append(commands.get(i));
        }
        return sb.toString();
    }

    /**
     * Only the handful of packages a working prefix genuinely cannot do without. Marking anything
     * else essential would make the label meaningless.
     */
    static boolean isEssential(String packageName) {
        return "base-files".equals(packageName) || "bash".equals(packageName)
            || "coreutils".equals(packageName) || "termux-tools".equals(packageName);
    }
}
