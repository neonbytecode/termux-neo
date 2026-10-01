package com.termux.app;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Command palette entries for installing and using
 * <a href="https://github.com/termux/proot-distro">proot-distro</a>, which runs Linux distributions
 * in a proot container from Termux <b>without root</b>. It installs Docker/OCI images, so any image
 * works; {@link DistroCatalog} lists the ones known to have arm64 builds.
 */
public final class ProotDistro {

    public static final String BINARY = "proot-distro";
    public static final String PROJECT_URL = "https://github.com/termux/proot-distro";
    /** Where proot-distro keeps containers, relative to Termux's prefix directory. */
    public static final String CONTAINERS_DIR = "var/lib/proot-distro/containers";

    private ProotDistro() {}

    /**
     * @param installed           whether the {@code proot-distro} binary exists in Termux's bin directory
     * @param installedContainers names of the containers that already exist
     */
    public static List<ShellAction> items(boolean installed, Set<String> installedContainers) {
        List<ShellAction> items = new ArrayList<>();
        if (!installed) {
            items.add(new ShellAction("Proot-Distro: Install tool (no root needed)", "pkg install -y proot-distro", false));
            items.add(new ShellAction("Proot-Distro: Preflight available storage", "df -h \"$PREFIX\"", true));
            return items;
        }

   items.add(new ShellAction("Proot-Distro: Preflight available storage", "df -h \"$PREFIX\"", true));
   items.add(new ShellAction("Proot-Distro: List installed distros", BINARY + " list", true));
   items.add(new ShellAction("Proot-Distro: List cached images", BINARY + " list --image", true));
   items.add(new ShellAction("Proot-Distro: Help", BINARY + " help", true));
   items.add(new ShellAction("Proot-Distro: Search Docker Hub…", BINARY + " search ", false));
   items.add(new ShellAction("Proot-Distro: Install image or rootfs…", BINARY + " install ", false));

        // Log in to what is installed; offer to install what is not (catalog entries show up when searching).
        for (DistroCatalog.Distro distro : DistroCatalog.all()) {
            if (installedContainers.contains(distro.name)) {
                items.add(new ShellAction("Proot-Distro: Log in to " + distro.label, BINARY + " login " + distro.name, false));
            } else {
                items.add(new ShellAction("Proot-Distro: Install " + distro.label,
                    BINARY + " install " + distro.image + " --name " + distro.name, false, true));
            }
        }

   items.add(new ShellAction("Proot-Distro: Log in…", BINARY + " login ", false));
   items.add(new ShellAction("Proot-Distro: Log in with shared home…", BINARY + " login --shared-home ", false));
   items.add(new ShellAction("Proot-Distro: Preview login command…", BINARY + " login --get-proot-cmd ", false));
   items.add(new ShellAction("Proot-Distro: Run a command in a distro…", BINARY + " run ", false));
   items.add(new ShellAction("Proot-Distro: Show running sessions", BINARY + " ps", true));
   items.add(new ShellAction("Proot-Distro: Stop a running session…", BINARY + " kill ", false));
   items.add(new ShellAction("Proot-Distro: Show container storage", "du -sh $PREFIX/" + CONTAINERS_DIR, true));
        items.add(new ShellAction("Proot-Distro: Back up a distro…", BINARY + " backup ", false));
        items.add(new ShellAction("Proot-Distro: Restore a distro…", BINARY + " restore ", false));
        items.add(new ShellAction("Proot-Distro: Rename a distro…", BINARY + " rename ", false));
        items.add(new ShellAction("Proot-Distro: Reset a distro…", BINARY + " reset ", false));
   items.add(new ShellAction("Proot-Distro: Remove a distro…", BINARY + " remove ", false));
   items.add(new ShellAction("Proot-Distro: Build a custom image…", BINARY + " build -t myapp:latest ", false));
   items.add(new ShellAction("Proot-Distro: Sync a custom image…", BINARY + " sync ", false));
   items.add(new ShellAction("Proot-Distro: Push files into a distro…", BINARY + " push ", false));
        items.add(new ShellAction("Proot-Distro: Clear download cache", BINARY + " clear-cache", false));
        items.add(new ShellAction("Proot-Distro: Update tool", "pkg upgrade -y proot-distro", false));
        return items;
    }
}
