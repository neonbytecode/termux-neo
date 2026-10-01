package com.termux.app;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The palette's collapsible groups.
 *
 * <p>Keys are part of the persisted expansion state, so they must stay stable once shipped;
 * titles are free to change. Every command names its category explicitly through
 * {@link PaletteCategory} rather than by matching on its title, because a title-matching rule
 * silently drops an unrecognised command into the fallback group and nothing catches it.
 */
public final class PaletteCategory {

    public static final String SESSIONS = "sessions";
    public static final String APPEARANCE = "appearance";
    public static final String TERMINAL = "terminal";
    public static final String SNIPPETS = "snippets";
    public static final String WORKSPACES = "workspaces";
    public static final String PROOT = "proot";
    public static final String CHROOT = "chroot";
    public static final String ANDROID = "android";
    public static final String CLIPBOARD = "clipboard";
    public static final String STORAGE = "storage";
    public static final String POWER = "power";
    public static final String NETWORK = "network";
    public static final String DEVELOP = "develop";
    public static final String TEXT = "text";
    public static final String REMOTE = "remote";
    public static final String API = "api";
    public static final String AUTOMATION = "automation";
    public static final String PACKAGES = "packages";
    public static final String SECURITY_NETWORK = "security-network";
    public static final String SECURITY_WEB = "security-web";
    public static final String SECURITY_REVERSE = "security-reverse";
    public static final String SECURITY_FORENSICS = "security-forensics";
    public static final String SECURITY_ANDROID = "security-android";
    public static final String MAINTENANCE = "maintenance";
    public static final String APP = "app";

    /** Declaration order is the order the headers appear in the palette. */
    private static final PaletteCategory[] ORDER = {
        new PaletteCategory(SESSIONS, "Sessions"),
        new PaletteCategory(APPEARANCE, "Appearance & themes"),
        new PaletteCategory(TERMINAL, "Terminal tools"),
        new PaletteCategory(CLIPBOARD, "Clipboard & text"),
        new PaletteCategory(TEXT, "Text & data tools"),
        new PaletteCategory(STORAGE, "Files & storage"),
        new PaletteCategory(DEVELOP, "Dev & git"),
        new PaletteCategory(REMOTE, "Remote & file transfer"),
        new PaletteCategory(NETWORK, "Network & web"),
        new PaletteCategory(POWER, "Power & battery"),
        new PaletteCategory(API, "Termux:API device"),
        new PaletteCategory(AUTOMATION, "Automation & scheduling"),
        new PaletteCategory(PACKAGES, "Package manager & installs"),
        new PaletteCategory(MAINTENANCE, "Packages & maintenance"),
        new PaletteCategory(SNIPPETS, "Snippets & history"),
        new PaletteCategory(WORKSPACES, "Workspaces"),
        new PaletteCategory(PROOT, "Proot-Distro"),
        new PaletteCategory(CHROOT, "Chroot-Distro"),
        new PaletteCategory(ANDROID, "Android tools"),
        new PaletteCategory(SECURITY_NETWORK, "Network scanning"),
        new PaletteCategory(SECURITY_WEB, "Web & recon"),
        new PaletteCategory(SECURITY_REVERSE, "Reverse engineering"),
        new PaletteCategory(SECURITY_FORENSICS, "Forensics & secrets"),
        new PaletteCategory(SECURITY_ANDROID, "Android & APK analysis"),
        new PaletteCategory(APP, "App & help"),
    };

    public final String key;
    public final String title;

    private PaletteCategory(String key, String title) {
        this.key = key;
        this.title = title;
    }

    public static List<PaletteCategory> all() {
        return Collections.unmodifiableList(Arrays.asList(ORDER));
    }

    /** @return the header shown before the commands in this group, or null if the key is unknown. */
    public static String titleOf(String key) {
        for (PaletteCategory category : ORDER) if (category.key.equals(key)) return category.title;
        return null;
    }

    /**
     * A command in a group with no header can never be opened, because collapsed groups are skipped
     * by key. Search still finds it, so the failure is easy to miss. Callers use this to catch a
     * typo'd or stale key while the list is being built.
     */
    public static boolean isKnown(String key) {
        return titleOf(key) != null;
    }
}
