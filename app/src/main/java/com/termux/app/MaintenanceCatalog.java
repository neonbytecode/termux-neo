package com.termux.app;

import java.util.ArrayList;
import java.util.List;

/**
 * Command palette entries for keeping the install healthy: updating packages, cleaning caches, and
 * the environment checks that catch a broken shell. The clean commands are typed only, because a
 * cache clear is not something to do from a menu by accident.
 */
public final class MaintenanceCatalog {

    /** These entries are long and mostly read-only, so they are marked search-only in the palette. */
    public static final boolean SEARCH_ONLY = true;

    public static final String PREFIX = "$PREFIX";

    private MaintenanceCatalog() {}

    public static List<ShellAction> items() {
        List<ShellAction> items = new ArrayList<>();

        items.add(new ShellAction("Maintenance: Update the package lists", "pkg update -y", false));
        items.add(new ShellAction("Maintenance: Upgrade everything", "pkg upgrade -y", false));
        items.add(new ShellAction("Maintenance: Upgrade one package…", "pkg upgrade -y ", false));
        items.add(new ShellAction("Maintenance: List installed packages", "pkg list-installed", true));
        items.add(new ShellAction("Maintenance: Search for a package…", "pkg search ", false));
        items.add(new ShellAction("Maintenance: Install a package…", "pkg install ", false));
        items.add(new ShellAction("Maintenance: Uninstall a package…", "pkg uninstall ", false));
        items.add(new ShellAction("Maintenance: Show what owns a file", "pkg which ", false));
        items.add(new ShellAction("Maintenance: List available upgrades", "apt list --upgradable", true));

        // Caches. Typed, not run, so nobody clears one from a menu by reflex.
        items.add(new ShellAction("Maintenance: Clear the apt cache", "apt clean", false));
        items.add(new ShellAction("Maintenance: Clear downloaded packages", "apt autoclean", false));
        items.add(new ShellAction("Maintenance: Remove packages no longer needed", "apt autoremove", false));
        items.add(new ShellAction("Maintenance: Show what is using space in $PREFIX", "du -sh " + PREFIX + "/* | sort -rh | head -20", true));
        items.add(new ShellAction("Maintenance: Clear the proot image cache", "proot-distro clear-cache", false));

        // Environment checks.
        items.add(new ShellAction("Maintenance: Show the prefix and home", "echo $PREFIX $HOME", true));
        items.add(new ShellAction("Maintenance: Check the shell works", "echo $SHELL && uname -a", true));
        items.add(new ShellAction("Maintenance: List the PATH", "echo $PATH | tr ':' '\\n'", true));
        items.add(new ShellAction("Maintenance: Find an orphaned library", "pkg list-installed | grep 'deinstalled'", true));
        items.add(new ShellAction("Maintenance: Check permissions on the prefix", "stat -c '%a %n' " + PREFIX + " " + PREFIX + "/bin/bash", true));
        items.add(new ShellAction("Maintenance: Reload the terminal config", "source ~/.bashrc", true));
        items.add(new ShellAction("Maintenance: Show running processes", "ps -A", true));
        items.add(new ShellAction("Maintenance: Show memory use", "free -h", true));
        items.add(new ShellAction("Maintenance: Show disk use", "df -h", true));
        items.add(new ShellAction("Maintenance: Read the system log", "logcat -d | tail -100", true));
        items.add(new ShellAction("Maintenance: Follow the system log", "logcat -v color", false));
        items.add(new ShellAction("Maintenance: Show device properties", "getprop | grep -i termux", true));
        return items;
    }
}
