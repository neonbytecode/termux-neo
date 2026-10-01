package com.termux.app;

import java.util.ArrayList;
import java.util.List;

/** Safe command-palette entries for optional Termux:API Android integrations. */
public final class AndroidTools {
    public static final String CLIPBOARD_BINARY = "termux-clipboard-get";

    private AndroidTools() {}

    public static List<ShellAction> items(boolean apiCommandsInstalled) {
        List<ShellAction> items = new ArrayList<>();
        if (!apiCommandsInstalled) {
            items.add(new ShellAction("Android tools: Install Termux:API commands", "pkg install -y termux-api", false));
            return items;
        }
        items.add(new ShellAction("Android tools: Read clipboard", "termux-clipboard-get", true));
        items.add(new ShellAction("Android tools: Write clipboard…", "termux-clipboard-set ", false));
        items.add(new ShellAction("Android tools: Show notification…", "termux-notification --title 'Termux Neo' --content ", false));
        items.add(new ShellAction("Android tools: Share text…", "termux-share -a send ", false));
        items.add(new ShellAction("Android tools: Open a file or URL…", "termux-open ", false));
        items.add(new ShellAction("Android tools: Battery status", "termux-battery-status", true));
        return items;
    }
}
