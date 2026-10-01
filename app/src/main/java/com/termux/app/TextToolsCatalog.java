package com.termux.app;

import java.util.ArrayList;
import java.util.List;

/**
 * Command palette entries for text and data wrangling: the tools that turn a file into something
 * else. These are the commands people copy out of documentation and retype constantly.
 */
public final class TextToolsCatalog {

    /** These entries are long and mostly read-only, so they are marked search-only in the palette. */
    public static final boolean SEARCH_ONLY = true;

    private TextToolsCatalog() {}

    public static List<ShellAction> items() {
        List<ShellAction> items = new ArrayList<>();

        // Looking.
        items.add(new ShellAction("Text: Search a file", "grep -n ", false));
        items.add(new ShellAction("Text: Search case-insensitively", "grep -in ", false));
        items.add(new ShellAction("Text: Search every file in a tree", "grep -rn ", false));
        items.add(new ShellAction("Text: Lines that do not match", "grep -v ", false));
        items.add(new ShellAction("Text: Find files by name", "find . -name ", false));
        items.add(new ShellAction("Text: Find files by size", "find . -size ", false));
        items.add(new ShellAction("Text: Find recently changed files", "find . -mtime -1 -type f", true));
        items.add(new ShellAction("Text: Count lines, words and bytes", "wc -lwc ", true));

        // Changing. Both are typed, since a global replace on the wrong path is not undoable.
        items.add(new ShellAction("Text: Replace text in a file", "sd ", false));
        items.add(new ShellAction("Text: In-place edit with sed", "sed -i ", false));
        items.add(new ShellAction("Text: Transform with sed", "sed ", false));
        items.add(new ShellAction("Text: Fields with awk", "awk -F '", true));
        items.add(new ShellAction("Text: Reorder columns", "column -t -s : ", true));

        // JSON, which most API output is.
        items.add(new ShellAction("Text: Pretty-print JSON", "jq .", true));
        items.add(new ShellAction("Text: Pull one field out of JSON", "jq -r '.", false));
        items.add(new ShellAction("Text: List JSON keys", "jq 'keys'", true));
        items.add(new ShellAction("Text: Filter JSON by a value", "jq 'select(.", false));

        // Cleaning up.
        items.add(new ShellAction("Text: Sort", "sort ", true));
        items.add(new ShellAction("Text: Sort and drop duplicates", "sort -u ", true));
        items.add(new ShellAction("Text: Count duplicates", "sort | uniq -c | sort -rn", true));
        items.add(new ShellAction("Text: Drop repeated lines", "uniq ", true));
        items.add(new ShellAction("Text: Strip trailing whitespace", "sed 's/[[:space:]]*$//'", true));
        items.add(new ShellAction("Text: Show invisible characters", "cat -A ", true));
        items.add(new ShellAction("Text: Number every line", "nl ", true));
        items.add(new ShellAction("Text: Truncate long lines", "cut -c1-200 ", true));
        items.add(new ShellAction("Text: Join lines into one", "tr '\\n' ' ' < ", true));

        // Chaining, which is where these tools earn their keep.
        items.add(new ShellAction("Text: Pipe a command into jq", "… | jq .", false));
        items.add(new ShellAction("Text: Pipe a command into grep", "… | grep -i ", false));
        items.add(new ShellAction("Text: Pipe a command into a pager", "… | less -S", true));
        items.add(new ShellAction("Text: Run a command for each result", "… | xargs -I {} ", false));
        items.add(new ShellAction("Text: Keep only the exit status", "… > /dev/null && echo ok", true));
        return items;
    }
}
