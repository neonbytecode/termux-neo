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
        public final String category;
        public final String packageNames;
        public final List<String> commands;

        private PackageTool(String label, String packageNames, String... commands) {
            this.label = label;
            this.category = categoryFor(label, packageNames);
            this.packageNames = packageNames;
            this.commands = Collections.unmodifiableList(Arrays.asList(commands));
        }
    }

    private static String categoryFor(String label, String packageName) {
        int separator = label.indexOf(" · ");
        if (separator > 0) {
            String group = label.substring(0, separator);
            if ("Build".equals(group) || "Language".equals(group)) return "Developer";
            if ("Docs".equals(group)) return "Documentation";
            if ("Archive".equals(group)) return "Files & Archives";
            if ("Database".equals(group) || "Server".equals(group)) return "Servers & Data";
            if ("Backup".equals(group)) return "Backup & Sync";
            if ("Editor".equals(group)) return "Editors";
            if ("System".equals(group)) return "System";
            return group;
        }
        switch (packageName) {
            case "jq": case "sd": case "less": case "nano": case "ripgrep": case "fd":
            case "tree": case "unzip": case "7zip": case "file": case "bc":
                return "Essentials";
            case "python": case "git": case "nodejs": case "clang": case "rust": case "golang":
            case "ruby": case "php": case "make": case "cmake": case "ninja": case "pkg-config":
            case "binutils": case "gdb": case "lldb": case "autoconf": case "automake":
            case "libtool": case "m4": case "patch": case "bison": case "flex": case "gettext":
            case "perl": case "deno": case "zig":
                return "Developer";
            case "openssh": case "rsync": case "netcat-openbsd": case "curl": case "wget":
            case "nmap": case "inetutils": case "net-tools": case "iproute2":
                return "Network";
            case "tmux": case "zsh": case "fish": case "starship": case "zoxide": case "fzf":
            case "eza": case "bat":
                return "Shell";
            case "procps": case "htop": case "cronie": case "fastfetch": case "ncdu":
                return "System";
            case "gnupg": case "openssl-tool": case "age":
                return "Security";
            case "mariadb": case "postgresql": case "redis": case "nginx": case "apache2":
                return "Servers & Data";
            case "imagemagick": case "ffmpeg":
                return "Media";
            case "micro": case "vim": case "emacs":
                return "Editors";
            case "rclone": case "restic":
                return "Backup & Sync";
            case "asciidoc": case "asciidoctor":
                return "Documentation";
            case "termux-api":
                return "Android Integration";
            case "proot-distro":
                return "Linux Environments";
            default:
                return "System";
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
        // termux-open is part of termux-tools, which is always installed, so it does not belong
        // in the list of commands this package provides.
        new PackageTool("Termux:API commands", "termux-api", "termux-battery-status", "termux-clipboard-get",
            "termux-clipboard-set", "termux-notification", "termux-share",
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
        // npm is its own package here, only Recommended by nodejs, so it is not listed as a
        // command nodejs provides.
        new PackageTool("Node.js", "nodejs", "node"),
        new PackageTool("npm packages", "npm", "npm", "npx"),
        new PackageTool("C/C++ compiler (Clang)", "clang", "clang", "clang++"),
        new PackageTool("Rust", "rust", "rustc", "cargo"),
        new PackageTool("Go", "golang", "go"),
        new PackageTool("Ruby", "ruby", "ruby", "gem"),
        new PackageTool("PHP", "php", "php"),
        new PackageTool("ImageMagick", "imagemagick", "convert", "magick", "identify"),
        new PackageTool("FFmpeg", "ffmpeg", "ffmpeg", "ffprobe"),
        new PackageTool("Archive tools (unzip)", "unzip", "unzip"),
        // The package is 7zip; p7zip was dropped and "pkg install p7zip" now fails outright.
        new PackageTool("Archive tools (7zip)", "7zip", "7z", "7zz"),
        // Additional curated Termux-main packages. Keep these package names in sync with the
        // upstream package recipes; candidates are hidden automatically when already installed.
        new PackageTool("Build · Make", "make", "make"),
        new PackageTool("Build · CMake", "cmake", "cmake"),
        new PackageTool("Build · Ninja", "ninja", "ninja"),
        new PackageTool("Build · pkg-config", "pkg-config", "pkg-config"),
        new PackageTool("Build · Binutils", "binutils", "as", "gar", "gobjdump", "greadelf",
            "gnm", "gaddr2line", "gprof"),
        new PackageTool("Build · GDB", "gdb", "gdb"),
        new PackageTool("Build · LLDB", "lldb", "lldb"),
        new PackageTool("Build · Autoconf", "autoconf", "autoconf"),
        new PackageTool("Build · Automake", "automake", "automake"),
        new PackageTool("Build · Libtool", "libtool", "libtoolize"),
        new PackageTool("Build · M4", "m4", "m4"),
        new PackageTool("Build · Patch", "patch", "patch"),
        new PackageTool("System · File identification", "file", "file"),
        new PackageTool("Security · GnuPG", "gnupg", "gpg"),
        new PackageTool("Security · OpenSSL tools", "openssl-tool", "openssl"),
        new PackageTool("Database · MariaDB", "mariadb", "mariadb", "mariadb-admin"),
        new PackageTool("Database · PostgreSQL", "postgresql", "psql", "postgres"),
        new PackageTool("Database · Redis", "redis", "redis-server", "redis-cli"),
        new PackageTool("Server · Nginx", "nginx", "nginx"),
        new PackageTool("Server · Apache HTTPD", "apache2", "httpd"),
        new PackageTool("Shell · Zsh", "zsh", "zsh"),
        new PackageTool("Shell · Fish", "fish", "fish"),
        new PackageTool("Editor · Micro", "micro", "micro"),
        new PackageTool("Editor · Vim", "vim", "vim"),
        new PackageTool("Editor · Emacs", "emacs", "emacs"),
        new PackageTool("Shell · Starship prompt", "starship", "starship"),
        new PackageTool("Shell · Zoxide navigation", "zoxide", "zoxide"),
        new PackageTool("Shell · Fuzzy finder", "fzf", "fzf"),
        new PackageTool("Shell · Eza listing", "eza", "eza"),
        new PackageTool("Shell · Bat pager", "bat", "bat"),
        new PackageTool("System · Fastfetch", "fastfetch", "fastfetch"),
        new PackageTool("System · Disk usage browser", "ncdu", "ncdu"),
        // nmap ships its own netcat as netcat-nmap and adds nping. There is no "ncat" binary in
        // this package, and none anywhere else either: netcat-openbsd installs only
        // netcat-openbsd, so a row promising ncat would name a command that cannot exist.
        new PackageTool("Network · Nmap", "nmap", "nmap", "nping", "netcat-nmap"),
        // ping is a termux-tools command, not an inetutils one.
        new PackageTool("Network · Inetutils", "inetutils", "ftp", "telnet"),
        new PackageTool("Network · Net-tools", "net-tools", "ifconfig", "netstat"),
        new PackageTool("Network · IP route tools", "iproute2", "ip"),
        new PackageTool("Network · Rclone", "rclone", "rclone"),
        new PackageTool("Backup · Restic", "restic", "restic"),
        new PackageTool("Security · Age encryption", "age", "age", "age-keygen"),
        new PackageTool("Language · Perl", "perl", "perl"),
        new PackageTool("Language · Deno", "deno", "deno"),
        new PackageTool("Language · Zig", "zig", "zig"),
        new PackageTool("Docs · AsciiDoc", "asciidoc", "asciidoc"),
        new PackageTool("Docs · Asciidoctor", "asciidoctor", "asciidoctor"),
        new PackageTool("System · Basic calculator", "bc", "bc"),
        new PackageTool("Build · Bison", "bison", "bison"),
        new PackageTool("Archive · BSD tar", "bsdtar", "bsdtar"),
        new PackageTool("Editor · ed", "ed", "ed"),
        new PackageTool("Build · Flex lexer", "flex", "flex"),
        new PackageTool("Build · Gettext", "gettext", "msgfmt", "msgmerge"),
        // chroot-distro is installed with pip, so python does not provide it as a command. The
        // install line below is built from the label rather than from a command here.
        new PackageTool("Rooted chroot-distro prerequisites", "python")
    ));

    private PackageManagerCatalog() {}

    public static List<PackageTool> tools() {
        List<PackageTool> ordered = new ArrayList<>(TOOLS);
        List<String> categoryOrder = Arrays.asList("Essentials", "Developer", "Shell", "Network", "System",
            "Security", "Editors", "Android Integration", "Linux Environments", "Servers & Data",
            "Media", "Backup & Sync", "Files & Archives", "Documentation", "Other");
        Collections.sort(ordered, (left, right) -> Integer.compare(
            categoryOrder.indexOf(left.category), categoryOrder.indexOf(right.category)));
        return Collections.unmodifiableList(ordered);
    }

    /** Category order puts broadly useful packages before specialist stacks. */
    public static List<String> categories() {
        List<String> categories = new ArrayList<>();
        String[] preferred = {"Essentials", "Developer", "Shell", "Network", "System", "Security",
            "Editors", "Android Integration", "Linux Environments", "Servers & Data", "Media",
            "Backup & Sync", "Files & Archives", "Documentation", "Other"};
        for (String category : preferred) {
            if ("Other".equals(category)) {
                categories.add(category);
                continue;
            }
            for (PackageTool tool : TOOLS) {
                if (category.equals(tool.category)) {
                    categories.add(category);
                    break;
                }
            }
        }
        return Collections.unmodifiableList(categories);
    }

    public static String categoryForPackage(String packageName) {
        for (PackageTool tool : TOOLS) {
            if (tool.packageNames.equals(packageName)) return tool.category;
        }
        return "Other";
    }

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
        // ncat is nmap's netcat elsewhere, which Termux names netcat-nmap.
        COMMAND_ALIASES.put("ncat", "nmap");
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
        for (PackageTool tool : tools()) {
            String title = "Install support: " + tool.label + " (" + tool.packageNames + ")";
            String command = "pkg install " + tool.packageNames;
            if ("Rooted chroot-distro prerequisites".equals(tool.label))
                command = "pkg install python && python -m pip install chroot-distro";
            items.add(new ShellAction(title, command, false, true));
        }
        return items;
    }
}
