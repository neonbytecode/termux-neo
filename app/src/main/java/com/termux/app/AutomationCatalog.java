package com.termux.app;

import java.util.ArrayList;
import java.util.List;

/**
 * Command palette entries for scheduling work: cron, the Android job scheduler, the boot add-on,
 * and the widget/shortcut add-ons. These all run commands when you are not looking at the terminal,
 * so anything destructive is typed rather than run.
 */
public final class AutomationCatalog {

    /** These entries are long and mostly read-only, so they are marked search-only in the palette. */
    public static final boolean SEARCH_ONLY = true;

    public static final String BOOT_DIR = ".termux/boot";
    public static final String SHORTCUTS_DIR = ".shortcuts";
    public static final String TASKS_DIR = ".shortcuts/tasks";

    private AutomationCatalog() {}

    public static List<ShellAction> items() {
        List<ShellAction> items = new ArrayList<>();

        // Cron. The crontab lives in Termux's own prefix, not the Android system one.
        // The package is cronie; "pkg install cron" fails because no package has that name.
        items.add(new ShellAction("Automation: Install cron", "pkg install -y cronie", false));
        items.add(new ShellAction("Automation: Open the crontab", "crontab -e", false));
        items.add(new ShellAction("Automation: Show the crontab", "crontab -l", true));
        items.add(new ShellAction("Automation: Start the cron daemon", "pgrep -x crond >/dev/null || crond", true));
        items.add(new ShellAction("Automation: Stop the cron daemon", "pkill -x crond", false));
        items.add(new ShellAction("Automation: Run a job every 5 minutes…", "*/5 * * * * ", false));
        items.add(new ShellAction("Automation: Run a job at boot…", "@reboot ", false));
        items.add(new ShellAction("Automation: List cron logs", "tail -n 50 $PREFIX/var/log/cron.log", true));

        // Android job scheduler, which survives reboots better than a shell loop does.
        items.add(new ShellAction("Automation: List scheduled jobs", "termux-job-scheduler -l", true));
        items.add(new ShellAction("Automation: Schedule a job…", "termux-job-scheduler --script ", false));
        items.add(new ShellAction("Automation: Schedule a periodic job…", "termux-job-scheduler --period ", false));
        items.add(new ShellAction("Automation: Cancel a job…", "termux-job-scheduler --cancel ", false));

        // Boot add-on. Files here run once the device finishes booting.
        items.add(new ShellAction("Automation: Create the boot directory", "mkdir -p ~/" + BOOT_DIR, true));
        items.add(new ShellAction("Automation: List boot scripts", "ls -l ~/" + BOOT_DIR, true));
        items.add(new ShellAction("Automation: Edit a boot script", "nano ~/" + BOOT_DIR + "/", false));
        items.add(new ShellAction("Automation: Start sshd on boot", "printf '#!/data/data/com.termux/files/usr/bin/sh\\ntermux-wake-lock\\nsshd\\n' > ~/" + BOOT_DIR + "/sshd && chmod 700 ~/" + BOOT_DIR + "/sshd", false));

        // Widget add-on. Foreground scripts show a terminal, tasks ones run in the background.
        items.add(new ShellAction("Automation: Create the shortcuts directory", "mkdir -p ~/" + SHORTCUTS_DIR + " ~/" + TASKS_DIR + " && chmod -R 700 ~/" + SHORTCUTS_DIR, true));
        items.add(new ShellAction("Automation: List widget shortcuts", "ls -l ~/" + SHORTCUTS_DIR, true));
        items.add(new ShellAction("Automation: Create a widget shortcut", "touch ~/" + SHORTCUTS_DIR + "/01-script.sh && chmod 700 ~/" + SHORTCUTS_DIR + "/01-script.sh", true));
        items.add(new ShellAction("Automation: Refresh the widget list", "am broadcast -n com.termux.widget/.TermuxWidgetProvider -a com.termux.widget.ACTION_REFRESH_WIDGET --ei appWidgetId 0", false));

        // Remote triggering from Tasker or another app needs an explicit opt-in property.
        items.add(new ShellAction("Automation: Check allow-external-apps", "grep allow-external-apps ~/.termux/termux.properties", true));
        items.add(new ShellAction("Automation: Open termux.properties", "nano ~/.termux/termux.properties", false));
        items.add(new ShellAction("Automation: Note on the RUN_COMMAND permission", "echo 'grant RUN_COMMAND from Android Settings > Apps > host app > Permissions'", true));
        return items;
    }
}
