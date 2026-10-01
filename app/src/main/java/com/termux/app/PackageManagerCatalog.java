package com.termux.app;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Searchable Termux package operations and install suggestions for optional launcher tools. */
public final class PackageManagerCatalog {

    /** Stable entries used by launcher commands and install suggestions. */
    public static final class PackageTool {
        public final String label;
        public final String packageNames;
        public final List<String> commands;

        private PackageTool(String label, String packageNames, String... commands) {
            this.label = label;
            this.packageNames = packageNames;
            this.commands = Collections.unmodifiableList(Arrays.asList(commands));
        }
    }

    private static final List<PackageTool> TOOLS = Collections.unmodifiableList(Arrays.asList(
        new PackageTool("JSON query (jq)", "jq", "jq"),
        new PackageTool("Search and replace (sd)", "sd", "sd"),
        new PackageTool("Pager (less)", "less", "less"),
        new PackageTool("SSH and SCP (OpenSSH)", "openssh", "ssh", "scp", "sftp", "sshd"),
        new PackageTool("Folder sync (rsync)", "rsync", "rsync"),
        new PackageTool("Python", "python", "python", "python3"),
        new PackageTool("Git", "git", "git"),
        new PackageTool("Nano editor", "nano", "nano"),
        new PackageTool("Process tools (procps)", "procps", "watch", "pgrep", "pkill"),
        new PackageTool("Cron scheduler", "cronie", "crontab", "crond"),
        new PackageTool("Termux:API commands", "termux-api", "termux-battery-status", "termux-clipboard-get",
            "termux-clipboard-set", "termux-notification", "termux-share", "termux-open",
            "termux-wifi-connectioninfo", "termux-wifi-scaninfo", "termux-job-scheduler"),
        new PackageTool("Proot-Distro", "proot-distro", "proot-distro"),
        // Termux packages this as netcat-openbsd and it installs a netcat-openbsd binary. There is
        // no "nc" here, so promising one would type a command that cannot run.
        new PackageTool("Netcat", "netcat-openbsd", "netcat-openbsd"),
        new PackageTool("HTTP download (curl)", "curl", "curl"),
        new PackageTool("HTTP download (wget)", "wget", "wget"),
        new PackageTool("Fast text search (ripgrep)", "ripgrep", "rg"),
        new PackageTool("Find files (fd)", "fd", "fd"),
        new PackageTool("Directory sizes and tree (tree)", "tree", "tree"),
        new PackageTool("Terminal multiplexer (tmux)", "tmux", "tmux"),
        new PackageTool("System monitor (htop)", "htop", "htop"),
        new PackageTool("Node.js", "nodejs", "node", "npm"),
        new PackageTool("C/C++ compiler (Clang)", "clang", "clang", "clang++"),
        new PackageTool("Rust", "rust", "rustc", "cargo"),
        new PackageTool("Go", "golang", "go"),
        new PackageTool("Ruby", "ruby", "ruby", "gem"),
        new PackageTool("PHP", "php", "php"),
        new PackageTool("ImageMagick", "imagemagick", "convert", "magick", "identify"),
        new PackageTool("FFmpeg", "ffmpeg", "ffmpeg", "ffprobe"),
        new PackageTool("Archive tools (unzip)", "unzip", "unzip"),
        new PackageTool("Archive tools (p7zip)", "p7zip", "7z"),
        new PackageTool("Rooted chroot-distro prerequisites", "python", "chroot-distro")
    ));

    private PackageManagerCatalog() {}

    public static List<PackageTool> tools() {
        return TOOLS;
    }

    /** Return the Termux package used by a launcher binary, or {@code null} when it is not cataloged. */
    /**
     * Names people actually type that no package installs under that spelling, mapped to the
     * package that provides the real thing. Termux ships binutils with a g prefix to avoid
     * clashing with the system, and netcat as netcat-openbsd, so "objdump" and "nc" are what
     * someone reaches for and what they will type at the prompt.
     */
    private static final Map<String, String> COMMAND_ALIASES = new HashMap<>();
    static {
        COMMAND_ALIASES.put("nc", "netcat-openbsd");
        COMMAND_ALIASES.put("netcat", "netcat-openbsd");
        COMMAND_ALIASES.put("objdump", "binutils");
        COMMAND_ALIASES.put("readelf", "binutils");
        COMMAND_ALIASES.put("addr2line", "binutils");
        COMMAND_ALIASES.put("nm", "binutils");
        COMMAND_ALIASES.put("ar", "binutils");
        COMMAND_ALIASES.put("ld", "binutils");
        COMMAND_ALIASES.put("strings", "binutils");
    }

    /**
     * Return the Termux package used by a launcher binary, or {@code null} when it is not cataloged.
     *
     * <p>A real installed binary wins over an alias, so a package that genuinely does provide the
     * name is never second-guessed by the table above.
     */
    public static String packageForCommand(String command) {
        if (command == null) return null;
        for (PackageTool tool : TOOLS) {
            if (tool.commands.contains(command)) return tool.packageNames;
        }
        return COMMAND_ALIASES.get(command);
    }

    /** Operations stay typed for review; {@code pkg} performs its own confirmation when run. */
    public static List<ShellAction> items() {
        List<ShellAction> items = new ArrayList<>();
        items.add(new ShellAction("Packages: Update package lists", "pkg update", false));
        items.add(new ShellAction("Packages: Upgrade installed packages", "pkg upgrade", false));
        items.add(new ShellAction("Packages: Search packages…", "pkg search ", false));
        items.add(new ShellAction("Packages: Install package names…", "pkg install ", false));
        items.add(new ShellAction("Packages: Remove package…", "pkg uninstall ", false));
        items.add(new ShellAction("Packages: List installed packages", "pkg list-installed", true));
        items.add(new ShellAction("Packages: Show package details…", "apt show ", false));
        items.add(new ShellAction("Packages: List available upgrades", "apt list --upgradable", true));
        items.add(new ShellAction("Packages: Find package owning a file…", "pkg which ", false));
        items.add(new ShellAction("Packages: Clean downloaded package cache", "apt clean", false));
        items.add(new ShellAction("Packages: Install several packages…", "pkg install ", false));
        for (PackageTool tool : TOOLS) {
            String title = "Install support: " + tool.label + " (" + tool.packageNames + ")";
            String command = "pkg install " + tool.packageNames;
            if ("Rooted chroot-distro prerequisites".equals(tool.label))
                command = "pkg install python && python -m pip install chroot-distro";
            items.add(new ShellAction(title, command, false, true));
        }
        return items;
    }
}
