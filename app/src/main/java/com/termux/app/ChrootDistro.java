package com.termux.app;

import java.util.ArrayList;
import java.util.List;

/**
 * Command palette entries for installing and using
 * <a href="https://github.com/sabamdarif/chroot-distro">chroot-distro</a> (a pip package that runs
 * Linux distributions in a chroot from Termux). It needs a rooted device. Anything that installs,
 * logs in or removes is only <em>typed</em> into the terminal so you can read it and press Enter;
 * only harmless read-only commands run immediately.
 */
public final class ChrootDistro {

    public static final String BINARY = "chroot-distro";
    public static final String PROJECT_URL = "https://github.com/sabamdarif/chroot-distro";
    public static final String CONTAINERS_DIR = "var/lib/chroot-distro";

    private ChrootDistro() {}

    /** @param installed whether the {@code chroot-distro} binary exists in Termux's bin directory */
    public static List<ShellAction> items(boolean installed) {
        List<ShellAction> items = new ArrayList<>();
        if (!installed) {
     items.add(new ShellAction("Chroot-Distro: Install tool (needs root)", "pkg install -y python && python -m pip install chroot-distro", false));
            items.add(new ShellAction("Chroot-Distro: Check root access", "su -c id", true));
            items.add(new ShellAction("Chroot-Distro: Preflight available storage", "df -h \"$PREFIX\"", true));
            return items;
        }
        items.add(new ShellAction("Chroot-Distro: List installed distros", BINARY + " list", true));
        items.add(new ShellAction("Chroot-Distro: Install Ubuntu 24.04", BINARY + " install ubuntu:24.04", false));
        items.add(new ShellAction("Chroot-Distro: Preflight available storage", "df -h \"$PREFIX\"", true));
        items.add(new ShellAction("Chroot-Distro: List detailed distro status", BINARY + " list -v", true));
        items.add(new ShellAction("Chroot-Distro: Install a distro…", BINARY + " install ", false));
        items.add(new ShellAction("Chroot-Distro: Search images…", BINARY + " search ", false));
        items.add(new ShellAction("Chroot-Distro: Log in to Ubuntu", BINARY + " login ubuntu", false));
   items.add(new ShellAction("Chroot-Distro: Log in…", BINARY + " login ", false));
   items.add(new ShellAction("Chroot-Distro: Log in with shared home…", BINARY + " login --shared-home ", false));
   items.add(new ShellAction("Chroot-Distro: Log in isolated…", BINARY + " login --isolated ", false));
   items.add(new ShellAction("Chroot-Distro: Preview chroot command…", BINARY + " login --get-chroot-cmd ", false));
   items.add(new ShellAction("Chroot-Distro: Run a command in a distro…", BINARY + " run ", false));
   items.add(new ShellAction("Chroot-Distro: Show running sessions", BINARY + " ps", true));
   items.add(new ShellAction("Chroot-Distro: Show container storage", "du -sh $PREFIX/" + CONTAINERS_DIR, true));
        items.add(new ShellAction("Chroot-Distro: Back up a distro…", BINARY + " backup ", false));
   items.add(new ShellAction("Chroot-Distro: Restore a distro…", BINARY + " restore ", false));
   items.add(new ShellAction("Chroot-Distro: Compare a distro rootfs…", BINARY + " diff ", false));
   items.add(new ShellAction("Chroot-Distro: Remove a distro…", BINARY + " remove ", false));
   items.add(new ShellAction("Chroot-Distro: Build a custom rootfs…", BINARY + " build ", false));
   items.add(new ShellAction("Chroot-Distro: Show tool info", BINARY + " info", true));
   items.add(new ShellAction("Chroot-Distro: Setup host (Linux only)", BINARY + " setup", false));
        items.add(new ShellAction("Chroot-Distro: Update tool", "pip install -U chroot-distro", false));
        items.add(new ShellAction("Chroot-Distro: Check root access", "su -c id", true));
        items.add(new ShellAction("Chroot-Distro: Help", BINARY + " help", true));
        return items;
    }
}
