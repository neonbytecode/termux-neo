package com.termux.app;

/**
 * A palette entry that sends {@link #command} to the current terminal session. Anything that
 * installs, logs in or deletes is only <em>typed</em> ({@code enter == false}) so you can read it
 * and press Enter yourself; only harmless read-only commands run immediately.
 */
public final class ShellAction {
    public final String title;
    public final String command;
    /** Press Enter after typing the command. */
    public final boolean enter;
    /** Large catalog entries stay out of the default palette list and only show up when searching. */
    public final boolean catalog;

    public ShellAction(String title, String command, boolean enter) {
        this(title, command, enter, false);
    }

    public ShellAction(String title, String command, boolean enter, boolean catalog) {
        this.title = title;
        this.command = command;
        this.enter = enter;
        this.catalog = catalog;
    }

    /** Palette hint: tells you whether the command runs or is just typed. */
    public String hint() {
        return enter ? "runs" : "types it";
    }
}
