package com.termux.app;

/** Small, shell-agnostic parser for the opt-in OSC 133/7 prompt markers. */
public final class ShellIntegration {
    public enum Event { PROMPT_START, COMMAND_START, COMMAND_END, WORKING_DIRECTORY, UNKNOWN }

    private ShellIntegration() {}

    public static Event event(String oscPayload) {
        if (oscPayload == null) return Event.UNKNOWN;
        if (oscPayload.equals("133;A")) return Event.PROMPT_START;
        if (oscPayload.equals("133;B")) return Event.COMMAND_START;
        if (oscPayload.startsWith("133;D")) return Event.COMMAND_END;
        if (oscPayload.startsWith("7;")) return Event.WORKING_DIRECTORY;
        return Event.UNKNOWN;
    }

    public static Integer exitStatus(String oscPayload) {
        if (oscPayload == null || !oscPayload.startsWith("133;D;")) return null;
        try {
            return Integer.valueOf(oscPayload.substring("133;D;".length()));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
