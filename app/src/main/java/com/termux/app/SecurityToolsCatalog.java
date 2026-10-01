package com.termux.app;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Security and reverse-engineering tooling, packaged for Termux.
 *
 * <p>Every entry here was checked against the Termux package repository rather than written from
 * memory, because the popular tools are not the ones that ship: {@code sqlmap}, {@code hydra},
 * {@code hashcat}, {@code john}, {@code aircrack-ng}, {@code tcpdump}, {@code tshark} and
 * {@code metasploit} are all absent, while {@code nmap}, {@code radare2}, {@code gitleaks},
 * {@code yara}, {@code binwalk}, {@code apktool} and {@code jadx} are present. A catalog that
 * promised the absent ones would just cost people time.
 *
 * <p>Two naming traps are baked in, because both cost real time to rediscover: the netcat package
 * installs a binary called {@code netcat-openbsd} and no {@code nc}, and the OpenSSL command line
 * lives in {@code openssl-tool} while {@code openssl} is only the library.
 *
 * <p>These tools act on systems, so nothing here runs on a tap. Every entry types a command and
 * stops, leaving the last keypress to the user, who then also gets to confirm they are pointing
 * the tool at something they are entitled to test. That is the same rule the rest of the palette
 * follows for anything that touches the world outside the app.
 */
public final class SecurityToolsCatalog {

    /** These lists are long and mostly read-only, so they appear when searching rather than by default. */
    public static final boolean SEARCH_ONLY = true;

    /** Grouping, matching the palette categories these entries are filed under. */
    public enum Group {
        NETWORK("Network scanning"),
        WEB("Web & recon"),
        REVERSE("Reverse engineering"),
        FORENSICS("Forensics & secrets"),
        ANDROID("Android & APK analysis");

        public final String title;

        Group(String title) {
            this.title = title;
        }
    }

    /** A package, the commands it provides, and the group it belongs to. */
    public static final class Tool {
        public final Group group;
        public final String packageName;
        public final String label;
        public final List<String> commands;

        Tool(Group group, String packageName, String label, String... commands) {
            this.group = group;
            this.packageName = packageName;
            this.label = label;
            this.commands = Collections.unmodifiableList(Arrays.asList(commands));
        }
    }

    private static final List<Tool> TOOLS = Collections.unmodifiableList(Arrays.asList(
        // Network scanning
        new Tool(Group.NETWORK, "nmap", "Host and port discovery",
            "nmap", "nping", "netcat-nmap"),
        new Tool(Group.NETWORK, "netcat-openbsd", "Raw TCP connect and listen",
            "netcat-openbsd"),
        new Tool(Group.NETWORK, "socat", "Relay and port forward",
            "socat", "socat1"),
        new Tool(Group.NETWORK, "traceroute", "Path to a host", "traceroute"),
        new Tool(Group.NETWORK, "dnsutils", "DNS lookups and reverse resolution",
            "dig", "host", "nslookup", "delv"),
        new Tool(Group.NETWORK, "whois", "Registry and ownership lookups", "whois"),
        new Tool(Group.NETWORK, "openssl-tool", "TLS inspection from the command line", "openssl"),

        // Web and recon
        new Tool(Group.WEB, "dirb", "Web content discovery", "dirb", "dirb-gendict"),
        new Tool(Group.WEB, "curl", "Scriptable HTTP client", "curl"),
        new Tool(Group.WEB, "wget", "HTTP downloader", "wget"),
        new Tool(Group.WEB, "gitleaks", "Scan git history for committed secrets", "gitleaks"),
        new Tool(Group.WEB, "jq", "Cut and filter JSON responses", "jq"),
        new Tool(Group.WEB, "git", "Clone and diff a target repository", "git"),

        // Reverse engineering
        new Tool(Group.REVERSE, "radare2", "Disassembler and debugger", "r2", "radare2", "rabin2", "rax2"),
        new Tool(Group.REVERSE, "binwalk", "Find and extract embedded files", "binwalk"),
        new Tool(Group.REVERSE, "upx", "Unpack compressed executables", "upx"),
        new Tool(Group.REVERSE, "gdb", "Native debugger", "gdb", "gcore", "gstack"),
        new Tool(Group.REVERSE, "strace", "Trace system calls", "strace"),
        new Tool(Group.REVERSE, "ltrace", "Trace library calls", "ltrace"),
        new Tool(Group.REVERSE, "binutils", "Disassembly and ELF inspection",
            "gobjdump", "greadelf", "gstrings", "gnm", "gar", "gstrip"),
        new Tool(Group.REVERSE, "file", "Identify a file by content", "file"),
        new Tool(Group.REVERSE, "patchelf", "Rewrite an ELF interpreter or library path", "patchelf"),

        // Forensics and secrets
        new Tool(Group.FORENSICS, "sleuthkit", "Filesystem and disk image analysis",
            "fls", "istat", "mmls", "fsstat", "blkls", "img_stat", "icat"),
        new Tool(Group.FORENSICS, "yara", "Pattern rules over binaries", "yara", "yarac"),
        new Tool(Group.FORENSICS, "exiftool", "Read and write file metadata", "exiftool"),
        new Tool(Group.FORENSICS, "file", "Identify a file by content", "file"),

        // Android and APK analysis
        new Tool(Group.ANDROID, "apktool", "Decode an APK to smali and resources", "apktool"),
        new Tool(Group.ANDROID, "jadx", "Decompile an APK to Java", "jadx"),
        new Tool(Group.ANDROID, "dex2jar", "Convert dex to jar for JVM tooling",
            "d2j-dex2jar", "dex-tools"),
        new Tool(Group.ANDROID, "binwalk", "Find and extract embedded files", "binwalk")
    ));

    private SecurityToolsCatalog() {}

    public static List<Tool> tools() {
        return TOOLS;
    }

    public static List<Tool> tools(Group group) {
        List<Tool> out = new ArrayList<>();
        for (Tool tool : TOOLS) if (tool.group == group) out.add(tool);
        return out;
    }

    /** The Termux package that provides a command, or null when it is not one of these. */
    public static String packageForCommand(String command) {
        if (command == null) return null;
        for (Tool tool : TOOLS) if (tool.commands.contains(command)) return tool.packageName;
        return null;
    }

    /**
     * The commands offered for a group, plus an install line per tool.
     *
     * <p>Every entry is typed and never run. A scan is an outward-facing act, and a command that
     * fires the moment a list row is touched would give away that decision to a mis-tap.
     */
    public static List<ShellAction> items(Group group) {
        Map<String, ShellAction> byCommand = new LinkedHashMap<>();
        for (Tool tool : tools(group)) {
            for (String command : tool.commands) {
                String command2 = command;
                if (byCommand.containsKey(command2)) continue;
                byCommand.put(command2, new ShellAction(
                    "Security: " + describe(command2, tool), command2 + " ", false));
            }
        }
        List<ShellAction> items = new ArrayList<>(byCommand.values());
        for (Tool tool : tools(group)) {
            items.add(new ShellAction("Install support: " + tool.label + " (" + tool.packageName + ")",
                "pkg install " + tool.packageName, false));
        }
        return items;
    }

    /** Palette entries for every group, for callers that do not split by category. */
    public static List<ShellAction> items() {
        List<ShellAction> items = new ArrayList<>();
        for (Group group : Group.values()) items.addAll(items(group));
        return items;
    }

    /** A short label for a bare command name. */
    static String describe(String command, Tool tool) {
        switch (command) {
            case "nmap": return "Port and service scan";
            case "nping": return "Probe a host without a full scan";
            case "netcat-openbsd": return "Raw TCP connect or listen";
            case "socat": return "Relay or forward a port";
            case "traceroute": return "Trace the path to a host";
            case "dig": return "Query DNS records";
            case "host": return "Resolve a name, short answers";
            case "nslookup": return "Resolve a name, interactive";
            case "delv": return "Query DNS with validation";
            case "whois": return "Look up registration";
            case "openssl": return "Inspect TLS or make certificates";
            case "dirb": return "Find paths on a web server";
            case "curl": return "Send a scripted HTTP request";
            case "wget": return "Download over HTTP";
            case "gitleaks": return "Find committed secrets";
            case "jq": return "Filter JSON";
            case "git": return "Work with a repository";
            case "r2": return "Open the disassembler";
            case "radare2": return "The disassembler under its long name";
            case "rabin2": return "Read binary headers";
            case "rax2": return "Convert between radare formats";
            case "binwalk": return "Find embedded files";
            case "upx": return "Unpack a compressed binary";
            case "gdb": return "Debug a native program";
            case "gcore": return "Dump a core file";
            case "gstack": return "Print a thread's stack";
            case "strace": return "Trace system calls";
            case "ltrace": return "Trace library calls";
            case "gobjdump": return "Disassemble";
            case "greadelf": return "Read ELF headers";
            case "gstrings": return "Extract strings from a binary";
            case "gnm": return "List symbols";
            case "gar": return "Create or list an archive";
            case "gstrip": return "Strip symbols";
            case "file": return "Identify a file";
            case "patchelf": return "Rewrite ELF headers";
            case "fls": return "List files in an image";
            case "istat": return "Show metadata for an inode";
            case "mmls": return "Show partition layout";
            case "fsstat": return "Show filesystem details";
            case "blkls": return "Extract a block range";
            case "img_stat": return "Show image details";
            case "icat": return "Extract by inode";
            case "yara": return "Match rules against a file";
            case "yarac": return "Compile a rules file";
            case "exiftool": return "Read or write metadata";
            case "apktool": return "Decode an APK";
            case "jadx": return "Decompile an APK";
            case "d2j-dex2jar": return "Convert dex to jar";
            case "dex-tools": return "Build or patch dex files";
            default: return tool.label;
        }
    }

    /** Install candidates, so the package manager can offer these too. */
    public static List<InstalledPackages.Candidate> candidates() {
        List<InstalledPackages.Candidate> out = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (Tool tool : TOOLS) {
            if (!seen.add(tool.packageName)) continue;
            out.add(new InstalledPackages.Candidate(tool.packageName, tool.label,
                "Provides " + String.join(", ", tool.commands), false));
        }
        return out;
    }
}
