package com.termux.app;

/** Pure state reducer for shell integration events consumed by the future per-session HUD. */
public final class SessionHudState {
    public final String workingDirectory;
    public final Integer lastExitStatus;
    public final boolean commandRunning;

    public SessionHudState(String workingDirectory, Integer lastExitStatus, boolean commandRunning) {
        this.workingDirectory = workingDirectory;
        this.lastExitStatus = lastExitStatus;
        this.commandRunning = commandRunning;
    }

    public static SessionHudState empty() { return new SessionHudState(null, null, false); }

    public SessionHudState reduce(String payload) {
        ShellIntegration.Event event = ShellIntegration.event(payload);
        if (event == ShellIntegration.Event.COMMAND_START)
            return new SessionHudState(workingDirectory, lastExitStatus, true);
        if (event == ShellIntegration.Event.COMMAND_END)
            return new SessionHudState(workingDirectory, ShellIntegration.exitStatus(payload), false);
        if (event == ShellIntegration.Event.WORKING_DIRECTORY) {
            String path = ShellIntegration.workingDirectory(payload);
            return path == null ? this : new SessionHudState(path, lastExitStatus, commandRunning);
        }
        return this;
    }
}
