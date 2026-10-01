package com.termux.app;

import com.termux.shared.termux.TermuxConstants;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Opt-in neon shell prompt and welcome banner for bash, zsh and fish. Adds or removes a clearly
 * marked block in each shell's startup file; nothing outside the markers is touched, and the
 * prompts use the 16 ANSI colors (yellow, cyan), so they follow the chosen theme.
 */
public final class NeonPrompt {

    static final String BEGIN = "# >>> termux-neo prompt >>>";
    static final String END = "# <<< termux-neo prompt <<<";

    /** The shells the prompt supports. */
    public enum Shell {
        BASH("bash", ".bashrc") {
            @Override
            String body() {
                return "printf '\\033[33m\u258c\\033[0m \\033[36mTERMUX NEO\\033[0m \\033[2m// shell online\\033[0m\\n'\n"
                    + "PS1='\\[\\e[36m\\]\\w\\[\\e[0m\\] \\[\\e[33m\\]\u276f\\[\\e[0m\\] '\n";
            }
        },
        ZSH("zsh", ".zshrc") {
            @Override
            String body() {
                return "printf '\\033[33m\u258c\\033[0m \\033[36mTERMUX NEO\\033[0m \\033[2m// shell online\\033[0m\\n'\n"
                    + "PROMPT='%F{cyan}%~%f %F{yellow}\u276f%f '\n";
            }
        },
        FISH("fish", ".config/fish/config.fish") {
            @Override
            String body() {
                return "function fish_greeting\n"
                    + "    set_color yellow; printf '\u258c'; set_color normal; printf ' '\n"
                    + "    set_color cyan; printf 'TERMUX NEO'; set_color normal\n"
                    + "    set_color brblack; printf ' // shell online\\n'; set_color normal\n"
                    + "end\n"
                    + "function fish_prompt\n"
                    + "    printf '\\033]133;D;%s\\007' $status\n"
                    + "    printf '\\033]133;A\\007'\n"
                    + "    set_color cyan; printf '%s' (prompt_pwd); set_color normal; printf ' '\n"
                    + "    set_color yellow; printf '\u276f '; set_color normal\n"
                    + "end\n";
            }
        };

        public final String binary;
        final String relativePath;

        Shell(String binary, String relativePath) {
            this.binary = binary;
            this.relativePath = relativePath;
        }

        /** Shell-specific lines, without the markers. */
        abstract String body();

        /** Optional OSC 133 hooks, kept in the marked block so installation remains reversible. */
        String integrationBlock() {
            if (this == BASH) {
                return "__termux_neo_prompt_command() { local status=$?; printf '\\033]133;D;%s\\007' \"$status\"; printf '\\033]133;B\\007'; printf '\\033]133;A\\007'; }\n"
                    + "PROMPT_COMMAND=__termux_neo_prompt_command${PROMPT_COMMAND:+;$PROMPT_COMMAND}\n";
            }
            if (this == ZSH) {
                return "precmd() { local status=$?; print -Pn '\\e]133;D;'$status'\\a'; print -Pn '\\e]133;A\\a'; }\n"
                    + "preexec() { print -Pn '\\e]133;B\\a'; }\n";
            }
            return "function fish_preexec --on-event fish_preexec\n"
                + "    printf '\\033]133;B\\007'\n"
                + "end\n";
        }

        /** The full marked block. */
        String block() {
            return BEGIN + "\n" + body() + integrationBlock() + END + "\n";
        }

        public File file() {
            return new File(TermuxConstants.TERMUX_HOME_DIR, relativePath);
        }

        /** Where the file shows in the palette, like {@code ~/.zshrc}. */
        public String displayPath() {
            return "~/" + relativePath;
        }

        /** Whether the shell itself is installed (the prompt can still be added before it is). */
        public boolean isShellInstalled() {
            return new File(TermuxConstants.TERMUX_BIN_PREFIX_DIR, binary).exists();
        }
    }

    private NeonPrompt() {}

    /** Insert {@code block} (idempotent: any existing block is replaced). */
    static String withBlock(String existing, String block) {
        String base = withoutBlock(existing);
        return base + (base.isEmpty() || base.endsWith("\n") ? "" : "\n") + block;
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

    public static boolean isInstalled(Shell shell) {
        try {
            File file = shell.file();
            return file.isFile() && new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).contains(BEGIN);
        } catch (IOException e) {
            return false;
        }
    }

    /** @return null on success, otherwise an error message. */
    public static String setInstalled(Shell shell, boolean install) {
        try {
            File file = shell.file();
            String existing = file.isFile() ? new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8) : "";
            String updated = install ? withBlock(existing, shell.block()) : withoutBlock(existing);
            if (updated.equals(existing)) return null;
            if (!install && updated.isEmpty() && shell != Shell.BASH) {
                // We created this file just for the prompt, so do not leave an empty one behind.
                Files.deleteIfExists(file.toPath());
                return null;
            }
            File parent = file.getParentFile();
            if (parent != null && !parent.isDirectory() && !parent.mkdirs()) return "Cannot create " + parent;
            Files.write(file.toPath(), updated.getBytes(StandardCharsets.UTF_8));
            return null;
        } catch (IOException e) {
            return e.getMessage();
        }
    }
}
