package com.termux.app;

import com.termux.shared.termux.TermuxConstants;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Opt-in neon shell prompt and welcome banner. Adds or removes a clearly marked block in ~/.bashrc; nothing outside
 * the markers is touched, and the prompt uses the 16 ANSI colors so it follows the chosen theme.
 */
public final class NeonPrompt {

    static final String BEGIN = "# >>> termux-neo prompt >>>";
    static final String END = "# <<< termux-neo prompt <<<";
    /** Banner plus a prompt in ANSI colors (yellow, cyan), so it follows the chosen theme. */
    static final String BLOCK = BEGIN + "\n"
        + "printf '\\033[33m\u258c\\033[0m \\033[36mTERMUX NEO\\033[0m \\033[2m// shell online\\033[0m\\n'\n"
        + "PS1='\\[\\e[36m\\]\\w\\[\\e[0m\\] \\[\\e[33m\\]\u276f\\[\\e[0m\\] '\n"
        + END + "\n";

    private NeonPrompt() {}

    private static File bashrc() {
        return new File(TermuxConstants.TERMUX_HOME_DIR, ".bashrc");
    }

    /** Insert the block (idempotent). Returns the new file contents. */
    static String withBlock(String existing) {
        return withoutBlock(existing) + (existing.isEmpty() || existing.endsWith("\n") ? "" : "\n") + BLOCK;
    }

    /** Remove the marked block if present. */
    static String withoutBlock(String existing) {
        int start = existing.indexOf(BEGIN);
        int end = existing.indexOf(END);
        if (start < 0 || end < start) return existing;
        int after = end + END.length();
        if (after < existing.length() && existing.charAt(after) == '\n') after++;
        return existing.substring(0, start) + existing.substring(after);
    }

    public static boolean isInstalled() {
        try {
            File file = bashrc();
            return file.isFile() && new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).contains(BEGIN);
        } catch (IOException e) {
            return false;
        }
    }

    /** @return null on success, otherwise an error message. */
    public static String setInstalled(boolean install) {
        try {
            File file = bashrc();
            String existing = file.isFile() ? new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8) : "";
            String updated = install ? withBlock(existing) : withoutBlock(existing);
            if (!updated.equals(existing)) Files.write(file.toPath(), updated.getBytes(StandardCharsets.UTF_8));
            return null;
        } catch (IOException e) {
            return e.getMessage();
        }
    }
}
