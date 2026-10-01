package com.termux.app;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import com.termux.app.activities.HelpActivity;
import com.termux.app.activities.SettingsActivity;
import com.termux.app.terminal.TermuxTerminalSessionActivityClient;
import com.termux.app.terminal.TermuxTerminalViewClient;
import com.termux.shared.termux.TermuxConstants;
import com.termux.shared.termux.shell.command.runner.terminal.TermuxSession;
import com.termux.terminal.TerminalSession;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Fuzzy-searchable list of app actions. Open with Ctrl+Alt+O or from the long-press menu.
 * Colors come from the activity's chrome colors so it matches the chosen theme.
 */
public final class CommandPalette {

    private static final class Command {
        final PaletteSearch.Entry entry;
        final String title;
        final String hint;
        final Runnable action;
        final String categoryKey;
        final boolean category;
        /** Shell history is not tracked as usage: it would bloat the preferences. */
        final boolean trackUsage;

        Command(String title, String hint, Runnable action) {
            this(title, title, hint, false, true, action, PaletteCategory.TERMINAL, false);
        }

        Command(String title, String hint, String categoryKey, Runnable action) {
            this(title, title, hint, false, true, action, categoryKey, false);
        }

        Command(String id, String title, String hint, boolean hiddenWhenEmpty, boolean trackUsage, Runnable action) {
            this(id, title, hint, hiddenWhenEmpty, trackUsage, action, PaletteCategory.TERMINAL, false);
        }

        Command(String id, String title, String hint, boolean hiddenWhenEmpty, boolean trackUsage,
                Runnable action, String categoryKey) {
            this(id, title, hint, hiddenWhenEmpty, trackUsage, action, categoryKey, false);
        }

        Command(String id, String title, String hint, boolean hiddenWhenEmpty, boolean trackUsage,
                Runnable action, String categoryKey, boolean category) {
            this.entry = new PaletteSearch.Entry(id, title, hiddenWhenEmpty, category || id.startsWith("hist:") ? "" : hint);
            this.title = title;
            this.hint = hint;
            this.trackUsage = trackUsage;
            this.action = action;
            this.categoryKey = categoryKey;
            this.category = category;
        }

        static Command category(String key, String title) {
            return new Command("category:" + key, title, "OPEN", false, false,
                () -> {}, key, true);
        }
    }

    private CommandPalette() {}

    /** The panel is at most this wide on large screens (like VS Code's centered palette). */
    private static final int MAX_PANEL_WIDTH_DP = 720;

    /**
     * The palette currently on screen, if any. Held so {@link #dismiss()} can close it when the
     * activity is destroyed; otherwise the dialog's window outlives the activity.
     */
    private static Dialog sVisible;
    private static final AtomicLong REQUESTS = new AtomicLong();

    /** Close the palette if it is showing. Safe to call when it is not. */
    public static void dismiss() {
        REQUESTS.incrementAndGet();
        Dialog dialog = sVisible;
        sVisible = null;
        if (dialog != null && dialog.isShowing()) {
            try {
                dialog.dismiss();
            } catch (IllegalArgumentException ignored) {
                // Window already gone with the activity.
            }
        }
    }

    public static void show(final TermuxActivity activity) {
        final long request = REQUESTS.incrementAndGet();
        final TerminalSession current = activity.getCurrentSession();
        // Snapshot the running sessions on the UI thread; the list is owned by the service.
        TermuxService service = activity.getTermuxService();
        final List<TermuxSession> running = service == null
            ? java.util.Collections.emptyList() : new ArrayList<>(service.getTermuxSessions());
        // Snippets, history and the proot container directory all live on disk and can be large,
        // so they are read off the UI thread before the panel opens.
        IO.execute(() -> {
            final List<Command> all = buildCommands(activity, current, running);
            activity.runOnUiThread(() -> {
                if (request != REQUESTS.get()) return;
                if (activity.isFinishing() || activity.isDestroyed()) return;
                present(activity, all);
            });
        });
    }

    private static void present(final TermuxActivity activity, final List<Command> all) {
        dismiss();
        final PaletteStore store = new PaletteStore(activity);
        final Map<String, PaletteSearch.Usage> usage = store.load();
        final List<Command> shown = new ArrayList<>();
        final Set<String> expandedCategories = new HashSet<>();
        refresh(all, shown, "", usage, expandedCategories);

        final NeoDesignScheme scheme = activity.getChromeScheme();
        final int text = scheme.text;
        final int accent = scheme.accent;
        final float density = activity.getResources().getDisplayMetrics().density;
        final int pad = NeoTokens.dp(activity.getResources(), NeoTokens.PALETTE_PADDING_DP);
        final int[] selected = {0};

        final Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, NeoTokens.dp(activity.getResources(), NeoTokens.PALETTE_BOTTOM_PADDING_DP));
        root.setBackground(NeoSurfaceFactory.panel(activity, scheme));

        final EditText input = new EditText(activity);
        input.setHint(scheme.design == NeoUiDesign.NEO ? "> TYPE A COMMAND" : "Search commands");
        input.setTypeface(scheme.design.monospace ? android.graphics.Typeface.MONOSPACE : android.graphics.Typeface.DEFAULT);
        input.setLetterSpacing(scheme.design.letterSpacing);
        input.setSingleLine(true);
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO | android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        input.setTextColor(text);
        input.setHintTextColor(androidx.core.graphics.ColorUtils.setAlphaComponent(text, NeoTokens.ALPHA_HINT));
        input.setBackgroundColor(Color.TRANSPARENT);
        input.setTextSize(17);
        input.setPadding(pad, pad, pad, pad);
        root.addView(input, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View divider = new View(activity);
        divider.setBackgroundColor(androidx.core.graphics.ColorUtils.setAlphaComponent(accent, 0x88));
        root.addView(divider, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.round(density)));

        final ListView list = new ListView(activity);
        list.setDivider(null);
        list.setSelector(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        final ArrayAdapter<Command> adapter = new ArrayAdapter<Command>(activity, 0, shown) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                LinearLayout row = new LinearLayout(activity);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                Command command = getItem(position);
                final boolean expanded = command.category && expandedCategories.contains(command.categoryKey);
                // Category headings stay visually compact so the launcher can show more sections
                // at once; the row still preserves a full touch target for reliable tapping.
                int rowPadding = NeoTokens.dp(activity.getResources(),
                    (command.category ? 2 : 10) * scheme.design.densityScale);
                row.setPadding(pad, rowPadding, pad, rowPadding);
                row.setMinimumHeight(NeoTokens.dp(activity.getResources(),
                    command.category ? 40 : NeoTokens.MIN_TOUCH_TARGET_DP));
                row.setContentDescription(command.category
                    ? command.title + ", " + (expanded ? "expanded" : "collapsed")
                    : command.title + (command.hint.isEmpty() ? "" : ", " + command.hint));
                boolean isSelected = position == selected[0];
                if (isSelected) row.setBackground(NeoSurfaceFactory.control(activity, scheme, true));

                TextView title = new TextView(activity);
                title.setText(command.category ? (expanded ? "▾ " : "▸ ") + command.title : command.title);
                title.setTextColor(isSelected ? accent : command.category ? scheme.accent2 : text);
                title.setTextSize(command.category ? 10 : 14);
                title.setTypeface(scheme.design.monospace ? android.graphics.Typeface.MONOSPACE : android.graphics.Typeface.DEFAULT,
                    command.category || isSelected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
                title.setLetterSpacing(command.category ? 0.04f : scheme.design.letterSpacing);
                title.setAllCaps(command.category);
                title.setSingleLine(true);
                title.setEllipsize(android.text.TextUtils.TruncateAt.END);
                row.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                if (!command.hint.isEmpty() && !(command.category && expanded)) {
                    TextView hint = new TextView(activity);
                    hint.setText(command.hint);
                    hint.setTextColor(accent);
                    hint.setTextSize(command.category ? 7 : 10);
                    hint.setTypeface(scheme.design.monospace ? android.graphics.Typeface.MONOSPACE : android.graphics.Typeface.DEFAULT);
                    int h = Math.round((command.category ? 5 : 8) * density);
                    int v = Math.round((command.category ? 2 : 3) * density);
                    hint.setPadding(h, v, h, v);
                    hint.setBackground(NeoSurfaceFactory.control(activity, scheme, false));
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    lp.setMarginStart(Math.round(10 * density));
                    row.addView(hint, lp);
                }
                return row;
            }
        };
        list.setAdapter(adapter);
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Shown instead of an empty list so a failed search reads as a result, not a glitch.
        final TextView empty = new TextView(activity);
        empty.setGravity(Gravity.CENTER_HORIZONTAL);
        empty.setTextColor(androidx.core.graphics.ColorUtils.setAlphaComponent(text, NeoTokens.ALPHA_HINT));
        empty.setTextSize(14);
        empty.setTypeface(scheme.design.monospace ? android.graphics.Typeface.MONOSPACE : android.graphics.Typeface.DEFAULT);
        empty.setPadding(pad, pad * 2, pad, pad * 2);
        root.addView(empty, 2, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        empty.setVisibility(View.GONE);

        // Footer: result count on the left, key hints on the right.
        final TextView footer = new TextView(activity);
        footer.setTextColor(androidx.core.graphics.ColorUtils.setAlphaComponent(text, NeoTokens.ALPHA_FOOTER));
        footer.setTextSize(11);
        footer.setTypeface(scheme.design.monospace ? android.graphics.Typeface.MONOSPACE : android.graphics.Typeface.DEFAULT);
        footer.setPadding(pad, Math.round(8 * density), pad, 0);
        root.addView(footer, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final Runnable update = () -> {
            adapter.notifyDataSetChanged();
            String query = input.getText().toString().trim();
            empty.setText("Nothing matches \u201c" + query + "\u201d");
            empty.setVisibility(shown.isEmpty() && !query.isEmpty() ? View.VISIBLE : View.GONE);
            list.setVisibility(shown.isEmpty() && !query.isEmpty() ? View.GONE : View.VISIBLE);
            footer.setText(shown.size() + (shown.size() == 1 ? " result" : " results") + "   \u2191\u2193 move   \u23ce run   esc close");
            if (!shown.isEmpty()) list.setSelection(selected[0]);
        };
        list.setOnItemClickListener((parent, view, position, id) -> {
            Command command = adapter.getItem(position);
            if (command != null && command.category) {
                if (!expandedCategories.add(command.categoryKey)) expandedCategories.remove(command.categoryKey);
                refresh(all, shown, input.getText().toString(), usage, expandedCategories);
                selected[0] = Math.min(selected[0], Math.max(0, shown.size() - 1));
                update.run();
            } else {
                run(dialog, store, command);
            }
        });
        update.run();

        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                refresh(all, shown, s.toString(), usage, expandedCategories);
                selected[0] = 0;
                update.run();
            }
        });

        // Arrow keys (or Ctrl+N / Ctrl+P) move the highlight; Enter runs it.
        input.setOnKeyListener((v, keyCode, event) -> {
            if (event.getAction() != android.view.KeyEvent.ACTION_DOWN || shown.isEmpty()) return false;
            boolean down = keyCode == android.view.KeyEvent.KEYCODE_DPAD_DOWN
                || (event.isCtrlPressed() && keyCode == android.view.KeyEvent.KEYCODE_N);
            boolean up = keyCode == android.view.KeyEvent.KEYCODE_DPAD_UP
                || (event.isCtrlPressed() && keyCode == android.view.KeyEvent.KEYCODE_P);
            if (!down && !up) return false;
            selected[0] = (selected[0] + (down ? 1 : shown.size() - 1)) % shown.size();
            update.run();
            return true;
        });
        input.setOnEditorActionListener((v, actionId, event) -> {
            if (!shown.isEmpty()) run(dialog, store, shown.get(Math.min(selected[0], shown.size() - 1)));
            return true;
        });

        dialog.setContentView(root);
        Window window = dialog.getWindow();
        if (window != null) {
            android.util.DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
            int widthDp = Math.round(metrics.widthPixels / density);
            NeoWindowClass.Size size = NeoWindowClass.width(widthDp);
            float widthFraction = size == NeoWindowClass.Size.COMPACT ? 0.96f
                : size == NeoWindowClass.Size.MEDIUM ? 0.88f : 0.72f;
            int maxWidthDp = size == NeoWindowClass.Size.LARGE || size == NeoWindowClass.Size.EXTRA_LARGE ? 840 : MAX_PANEL_WIDTH_DP;
            int width = Math.min(Math.round(metrics.widthPixels * widthFraction), Math.round(maxWidthDp * density));
            window.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            final int topOffset = NeoTokens.dp(activity.getResources(), NeoTokens.PALETTE_TOP_OFFSET_DP);
            final int bottomGap = NeoTokens.dp(activity.getResources(), NeoTokens.PALETTE_BOTTOM_GAP_DP);
            final int maxHeight = Math.round(metrics.heightPixels * 0.78f);
            window.setLayout(width, maxHeight);
            window.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
            WindowManager.LayoutParams params = window.getAttributes();
            params.y = topOffset;
            if (NeoEffects.blur(activity, scheme.design) && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
                params.setBlurBehindRadius(NeoTokens.dp(activity.getResources(), 28));
                params.dimAmount = 0.10f;
            } else {
                params.dimAmount = 0.24f;
            }
            window.setAttributes(params);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
                | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

            // Keep the whole panel (including the footer) above the on-screen keyboard: follow the
            // visible display area and shrink the window to fit whenever it changes.
            installKeyboardResize(root, window, width, maxHeight, bottomGap);
        }
        dialog.setOnDismissListener(d -> {
            if (sVisible == dialog) sVisible = null;
        });
        sVisible = dialog;
        dialog.show();
        input.requestFocus();
    }

    /**
     * Shrink the palette window to whatever is left above the on-screen keyboard, re-evaluated on
     * every global layout so it follows the keyboard appearing and disappearing.
     *
     * <p>Extracted so the behaviour is reachable from a test: this emulator's IME reports itself
     * visible while rendering no keyboard, so the path cannot be checked by hand here.
     *
     * <p>The visible frame is in the <em>dialog window's</em> coordinate space and the window is
     * already offset from the top of the screen, so the top offset is deliberately not subtracted
     * again. Doing so under-sized the panel by that much every time the keyboard was up.
     *
     * @param bottomGap pixels to keep between the panel and the keyboard
     */
    static void installKeyboardResize(final View root, final Window window, final int width,
                                      final int maxHeight, final int bottomGap) {
        final int[] appliedHeight = {maxHeight};
        root.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
            android.graphics.Rect visible = new android.graphics.Rect();
            root.getWindowVisibleDisplayFrame(visible);
            int fit = PaletteGeometry.fitHeight(visible.bottom, bottomGap, maxHeight);
            // A collapsed visible frame means "ignore", not "collapse the panel".
            if (fit > 0 && fit != appliedHeight[0]) {
                appliedHeight[0] = fit;
                window.setLayout(width, fit);
            }
        });
    }

    private static void run(Dialog dialog, PaletteStore store, Command command) {
        dismiss();
        if (command == null) return;
        if (command.trackUsage) store.record(command.entry.id);
        command.action.run();
    }

    private static void refresh(List<Command> all, List<Command> out, String query,
                                Map<String, PaletteSearch.Usage> usage, Set<String> expandedCategories) {
        boolean searching = query != null && !query.trim().isEmpty();
        List<PaletteSearch.Entry> entries = new ArrayList<>(all.size());
        List<Command> candidates = new ArrayList<>(all.size());
        for (Command command : all) {
            String category = command.categoryKey;
            if (!command.category && !searching && !expandedCategories.contains(category)) continue;
            entries.add(command.entry);
            candidates.add(command);
        }
        out.clear();
        for (int index : PaletteSearch.search(entries, query, usage)) out.add(candidates.get(index));
    }

    private static Command shellCommand(final ShellAction item, final TerminalSession session) {
        return shellCommand(item, session, PaletteCategory.TERMINAL);
    }

    private static Command shellCommand(final ShellAction item, final TerminalSession session, final String categoryKey) {
        return new Command("act:" + item.title, item.title, item.hint(), item.catalog, true,
            () -> sendText(session, item.command, item.enter), categoryKey);
    }

    /**
     * A bulk catalog entry. These lists run to hundreds of commands, so they are hidden unless the
     * user is searching: a collapsed palette showing 200 rows would defeat the grouping entirely.
     */
    private static Command catalogCommand(final ShellAction item, final TerminalSession session,
                                          final String categoryKey) {
        return new Command("act:" + item.title, item.title, item.hint(), true, true,
            () -> sendText(session, item.command, item.enter), categoryKey);
    }

    /** Map a security group onto its palette category. */
    private static String categoryKeyFor(SecurityToolsCatalog.Group group) {
        switch (group) {
            case NETWORK: return PaletteCategory.SECURITY_NETWORK;
            case WEB: return PaletteCategory.SECURITY_WEB;
            case REVERSE: return PaletteCategory.SECURITY_REVERSE;
            case FORENSICS: return PaletteCategory.SECURITY_FORENSICS;
            default: return PaletteCategory.SECURITY_ANDROID;
        }
    }

    /**
     * Fail loudly if a command names a group that has no header, which would make it reachable only
     * through search. This replaces the old title-matching fallback, which hid the same mistake by
     * quietly dropping unmatched commands into "terminal".
     */
    private static void assertCategoriesDeclared(List<Command> commands) {
        List<String> unknown = new ArrayList<>();
        for (Command command : commands) {
            if (command.category) continue;
            if (!PaletteCategory.isKnown(command.categoryKey)) unknown.add(command.title);
        }
        requireDeclaredGroups(unknown);
    }

    /**
     * @param commandTitles commands whose group has no header, paired with the key they asked for
     * @throws IllegalStateException if any is undeclared
     */
    static void requireDeclaredGroups(List<String> commandTitles) {
        if (!commandTitles.isEmpty())
            throw new IllegalStateException("Commands in undeclared palette groups: " + commandTitles);
    }

    private static void addClipboardCommands(List<Command> commands,
                                             final TermuxTerminalViewClient view, final TerminalSession current) {
        String cat = PaletteCategory.CLIPBOARD;
        // The view client owns copy mode and the clipboard bridge, so these are real actions rather
        // than text typed into the shell.
        commands.add(new Command("Paste from clipboard", "", cat, view::doPaste));
        commands.add(new Command("Share selected text", "", cat, view::shareSelectedText));
        commands.add(new Command("Read Android clipboard", "termux-clipboard-get", cat,
            () -> sendText(current, "termux-clipboard-get", true)));
        commands.add(new Command("Copy file contents to clipboard…", "termux-clipboard-set < ", cat,
            () -> sendText(current, "termux-clipboard-set < ", false)));
    }

    private static void addStorageCommands(List<Command> commands, final TermuxActivity activity,
                                           final TerminalSession current) {
        String cat = PaletteCategory.STORAGE;
        commands.add(new Command("Request storage permission", "Android 11+ needs it", cat,
            () -> activity.requestStoragePermission(false)));
        commands.add(new Command("Go to home directory", "cd ~", cat, () -> sendText(current, "cd ~", true)));
        commands.add(new Command("Open shared storage", "cd /sdcard", cat,
            () -> sendText(current, "cd /sdcard", true)));
        commands.add(new Command("Open downloads", "~/storage/downloads", cat,
            () -> sendText(current, "cd ~/storage/downloads", true)));
        commands.add(new Command("List large files", "du -ah . | sort -rh | head", cat,
            () -> sendText(current, "du -ah . | sort -rh | head -20", true)));
        commands.add(new Command("Disk free", "df -h", cat, () -> sendText(current, "df -h", true)));
    }

    private static void addDevelopCommands(List<Command> commands, final TerminalSession current) {
        String cat = PaletteCategory.DEVELOP;
        commands.add(new Command("Clone a git repository", "git clone ", cat,
            () -> sendText(current, "git clone ", false)));
        commands.add(new Command("Git status", "git status", cat, () -> sendText(current, "git status", true)));
        commands.add(new Command("Git log, compact", "git log --oneline", cat,
            () -> sendText(current, "git log --oneline | head -20", true)));
        commands.add(new Command("Git add everything", "git add -A", cat, () -> sendText(current, "git add -A", true)));
        commands.add(new Command("Git commit", "git commit", cat, () -> sendText(current, "git commit", false)));
        commands.add(new Command("Git push", "git push", cat, () -> sendText(current, "git push", false)));
        commands.add(new Command("Edit a file in nano", "nano ", cat, () -> sendText(current, "nano ", false)));
        commands.add(new Command("Run a script", "bash ", cat, () -> sendText(current, "bash ", false)));
        commands.add(new Command("Watch a command re-run", "watch -n 2 ", cat,
            () -> sendText(current, "watch -n 2 ", false)));
        commands.add(new Command("Search and replace", "sd ", cat, () -> sendText(current, "sd ", false)));
        commands.add(new Command("Tail a log file", "tail -f ", cat, () -> sendText(current, "tail -f ", false)));
    }

    private static void addNetworkCommands(List<Command> commands, final TerminalSession current) {
        String cat = PaletteCategory.NETWORK;
        commands.add(new Command("Show IP addresses", "ip addr", cat, () -> sendText(current, "ip addr", true)));
        commands.add(new Command("Show Wi-Fi connection info", "termux-wifi-connectioninfo", cat,
            () -> sendText(current, "termux-wifi-connectioninfo", true)));
        commands.add(new Command("Scan Wi-Fi networks", "termux-wifi-scaninfo", cat,
            () -> sendText(current, "termux-wifi-scaninfo", true)));
        commands.add(new Command("Download a file", "curl -O ", cat, () -> sendText(current, "curl -O ", false)));
        commands.add(new Command("Download and extract", "curl | tar ", cat,
            () -> sendText(current, "curl -L ", false)));
        commands.add(new Command("Start an HTTP server", "python -m http.server 8000", cat,
            () -> sendText(current, "python -m http.server 8000", true)));
        commands.add(new Command("Forward a local port over SSH", "ssh -L ", cat,
            () -> sendText(current, "ssh -L ", false)));
        commands.add(new Command("Open a URL in the browser", "termux-open-url", cat,
            () -> sendText(current, "termux-open-url ", false)));
    }

    private static void addPowerCommands(List<Command> commands, final TerminalSession current) {
        String cat = PaletteCategory.POWER;
        commands.add(new Command("Acquire a wake lock", "termux-wake-lock", cat,
            () -> sendText(current, "termux-wake-lock", true)));
        commands.add(new Command("Release the wake lock", "termux-wake-unlock", cat,
            () -> sendText(current, "termux-wake-unlock", true)));
        commands.add(new Command("Show battery status", "termux-battery-status", cat,
            () -> sendText(current, "termux-battery-status", true)));
        commands.add(new Command("Vibrate", "termux-vibrate", cat,
            () -> sendText(current, "termux-vibrate", true)));
        commands.add(new Command("Screen brightness", "termux-brightness ", cat,
            () -> sendText(current, "termux-brightness ", false)));
        commands.add(new Command("Show memory usage", "free -h", cat, () -> sendText(current, "free -h", true)));
        commands.add(new Command("Show running processes", "ps -A", cat, () -> sendText(current, "ps -A", true)));
    }

    /** Names of existing proot-distro containers (directories under its containers folder). */
    private static java.util.Set<String> installedProotContainers() {
        java.util.Set<String> names = new java.util.HashSet<>();
        File[] dirs = new File(TermuxConstants.TERMUX_PREFIX_DIR_PATH, ProotDistro.CONTAINERS_DIR).listFiles();
        if (dirs != null) {
            for (File dir : dirs) if (dir.isDirectory()) names.add(dir.getName());
        }
        return names;
    }

    /** Send text to the session as if typed; {@code enter} also presses Enter. */
    private static void sendText(TerminalSession session, String text, boolean enter) {
        if (session == null) return;
        byte[] bytes = (enter ? text + "\r" : text).getBytes(StandardCharsets.UTF_8);
        session.write(bytes, 0, bytes.length);
    }

    /**
     * Build the command list. Runs off the UI thread, so anything read from disk or from the
     * session service must be captured as a parameter rather than queried from the activity here.
     *
     * @param current the session commands are typed into, or null when there is none
     */
    private static List<Command> buildCommands(final TermuxActivity activity, final TerminalSession current,
                                               final List<TermuxSession> running) {
        final List<Command> commands = new ArrayList<>();
        final TermuxTerminalSessionActivityClient sessions = activity.getTermuxTerminalSessionClient();
        final TermuxTerminalViewClient view = activity.getTermuxTerminalViewClient();

        for (PaletteCategory category : PaletteCategory.all())
            commands.add(Command.category(category.key, category.title));

        final String sessionsCat = PaletteCategory.SESSIONS;
        commands.add(new Command("New session", "Ctrl+Alt+C", sessionsCat, () -> sessions.addNewSession(false, null)));
        commands.add(new Command("New failsafe session", "", sessionsCat, () -> sessions.addNewSession(true, null)));
        commands.add(new Command("Next session", "Ctrl+Alt+N", sessionsCat, () -> sessions.switchToSession(true)));
        commands.add(new Command("Previous session", "Ctrl+Alt+P", sessionsCat, () -> sessions.switchToSession(false)));
        if (current != null)
            commands.add(new Command("Rename session", "Ctrl+Alt+R", sessionsCat, () -> sessions.renameSession(current)));

        for (int i = 0; i < running.size(); i++) {
            final int index = i;
            TerminalSession session = running.get(i).getTerminalSession();
            if (session == null) continue;
            String name = session.mSessionName == null || session.mSessionName.isEmpty() ? session.getTitle() : session.mSessionName;
            commands.add(new Command("Switch to session [" + (i + 1) + "]" + (name == null || name.isEmpty() ? "" : " " + name),
                "", sessionsCat, () -> sessions.switchToSession(index)));
        }

        List<String> workspaceNames = new ArrayList<>();
        for (TermuxSession runningSession : running) {
            TerminalSession terminal = runningSession.getTerminalSession();
            if (terminal != null) workspaceNames.add(SessionTabs.name(terminal));
        }
        final WorkspaceSnapshot currentWorkspace = new WorkspaceSnapshot("Last workspace", workspaceNames);
        final String workspacesCat = PaletteCategory.WORKSPACES;
        commands.add(new Command("Workspace: Save current sessions", workspaceNames.size() + " sessions", workspacesCat, () -> {
            WorkspaceStore.save(activity, currentWorkspace);
            activity.showToast("Saved " + currentWorkspace.sessionNames.size() + " sessions.", false);
        }));
        commands.add(new Command("Workspace: Save as named workspace…", workspaceNames.size() + " sessions", workspacesCat, () -> {
            final EditText name = new EditText(activity);
            name.setSingleLine(true);
            name.setHint("Workspace name");
            new android.app.AlertDialog.Builder(activity)
                .setTitle("Save workspace")
                .setView(name)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    WorkspaceSnapshot named = new WorkspaceSnapshot(name.getText().toString(), workspaceNames);
                    boolean saved = WorkspaceStore.saveNamed(activity, named);
                    activity.showToast(saved ? "Saved workspace “" + named.name + "”."
                        : "Workspace limit reached (" + WorkspaceStore.MAX_NAMED + ").", false);
                }).show();
        }));
        final WorkspaceSnapshot savedWorkspace = WorkspaceStore.load(activity);
        if (savedWorkspace != null && !savedWorkspace.sessionNames.isEmpty()) {
            commands.add(new Command("Workspace: Restore last workspace (add sessions)…",
                savedWorkspace.sessionNames.size() + " sessions", workspacesCat, () -> new android.app.AlertDialog.Builder(activity)
                    .setTitle("Restore workspace")
                    .setMessage("Add " + savedWorkspace.sessionNames.size() + " named sessions to the current workspace?")
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                        for (String name : savedWorkspace.sessionNames) sessions.addNewSession(false, name);
                    }).show()));
        }
        for (WorkspaceSnapshot named : WorkspaceStore.listNamed(activity)) {
            if (named.sessionNames.isEmpty()) continue;
            commands.add(new Command("Workspace: Restore “" + named.name + "”…",
                named.sessionNames.size() + " sessions", workspacesCat, () -> new android.app.AlertDialog.Builder(activity)
                    .setTitle("Restore “" + named.name + "”")
                    .setMessage("Add " + named.sessionNames.size() + " named sessions to the current workspace?")
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                        for (String name : named.sessionNames) sessions.addNewSession(false, name);
                    }).show()));
        }

        commands.add(new Command("Change theme…", "", PaletteCategory.APPEARANCE, activity::showThemePicker));
        // Neon prompt: one toggle per shell, plus install/remove for all of them at once.
        boolean anyMissing = false, anyInstalled = false;
        for (final NeonPrompt.Shell shell : NeonPrompt.Shell.values()) {
            final boolean on = NeonPrompt.isInstalled(shell);
            anyMissing |= !on;
            anyInstalled |= on;
            commands.add(new Command((on ? "Remove" : "Install") + " Neo prompt + welcome banner (" + shell.binary + ")", shell.displayPath(), PaletteCategory.APPEARANCE, () -> {
                String error = NeonPrompt.setInstalled(shell, !on, NeoPreferences.welcomeBannerStyle(activity));
                String done = error != null ? error
                    : (on ? "Neon prompt removed from " : "Neon prompt added to ") + shell.displayPath() + ". Open a new session."
                    + (!on && !shell.isShellInstalled() ? " Run: pkg install " + shell.binary : "");
                activity.showToast(done, true);
            }));
        }
        if (anyMissing) {
            commands.add(new Command("Install Neo prompt + welcome banner (all shells)", "bash zsh fish", PaletteCategory.APPEARANCE, () -> {
                StringBuilder problems = new StringBuilder();
                for (NeonPrompt.Shell shell : NeonPrompt.Shell.values()) {
                    String error = NeonPrompt.setInstalled(shell, true, NeoPreferences.welcomeBannerStyle(activity));
                    if (error != null) problems.append(shell.binary).append(": ").append(error).append(' ');
                }
                activity.showToast(problems.length() > 0 ? problems.toString()
                    : "Neon prompt added for bash, zsh and fish. Open a new session.", true);
            }));
        }
        if (anyInstalled) {
            commands.add(new Command("Remove Neo prompt + welcome banner (all shells)", "bash zsh fish", PaletteCategory.APPEARANCE, () -> {
                StringBuilder problems = new StringBuilder();
                for (NeonPrompt.Shell shell : NeonPrompt.Shell.values()) {
                    String error = NeonPrompt.setInstalled(shell, false, NeoPreferences.welcomeBannerStyle(activity));
                    if (error != null) problems.append(shell.binary).append(": ").append(error).append(' ');
                }
                activity.showToast(problems.length() > 0 ? problems.toString() : "Neon prompt removed from all shells.", true);
            }));
        }
        commands.add(new Command("Toggle keyboard", "Ctrl+Alt+K", view::onToggleSoftKeyboardRequest));
        commands.add(new Command("Increase font size", "Ctrl+Alt++", () -> view.changeFontSize(true)));
        commands.add(new Command("Decrease font size", "Ctrl+Alt+-", () -> view.changeFontSize(false)));
        commands.add(new Command("Select URL", "Ctrl+Alt+U", view::showUrlSelection));
        commands.add(new Command("Search scrollback", "search", view::showScrollbackSearch));
        commands.add(new Command("Search command history…", "history | grep ", () -> sendText(current, "history | grep ", false)));
        commands.add(new Command("Share transcript", "", PaletteCategory.APP, view::shareSessionTranscript));
        commands.add(new Command("Toggle keep screen on", "", PaletteCategory.POWER, activity::toggleKeepScreenOn));
        if (current != null) {
            commands.add(new Command("Reset terminal", "", PaletteCategory.TERMINAL, () -> activity.onResetTerminalSession(current)));
            commands.add(new Command("Kill process", "", PaletteCategory.SESSIONS, () -> activity.showKillSessionDialog(current)));
        }
        commands.add(new Command("Open session drawer", "Ctrl+Alt+→", PaletteCategory.SESSIONS, () -> activity.getDrawer().openDrawer(Gravity.START)));
        // User snippets (~/.termux/snippets) and an "edit" entry to create/change them.
        File snippetsFile = new File(TermuxConstants.TERMUX_HOME_DIR, ".termux/snippets");
        for (PaletteSources.Snippet snippet : PaletteSources.parseSnippets(PaletteSources.readTail(snippetsFile, PaletteSources.MAX_SNIPPET_BYTES))) {
            commands.add(new Command("snip:" + snippet.name, snippet.name, snippet.run ? "snippet" : "snippet ⏎",
                false, true, () -> sendText(current, snippet.command, snippet.run), PaletteCategory.SNIPPETS));
        }
        if (current != null) {
            commands.add(new Command("Edit snippets", "~/.termux/snippets", PaletteCategory.SNIPPETS,
                () -> sendText(current, "mkdir -p ~/.termux && ${EDITOR:-nano} ~/.termux/snippets", true)));

            // Shell history is searchable but hidden until you type, and is typed (not run) so you can edit it.
            File history = new File(TermuxConstants.TERMUX_HOME_DIR, ".bash_history");
            List<String> recentHistory = PaletteSources.parseHistory(
                PaletteSources.readTail(history, PaletteSources.MAX_HISTORY_BYTES), PaletteSources.HISTORY_LIMIT);
            for (String line : recentHistory) {
                String title = "$ " + (line.length() > 80 ? line.substring(0, 79) + "…" : line);
                commands.add(new Command("hist:" + line, title, "history", true, false, () -> sendText(current, line, false), PaletteCategory.SNIPPETS));
            }
            if (!recentHistory.isEmpty()) {
                commands.add(new Command("Rerun last command (typed only)", "history", PaletteCategory.SNIPPETS,
                    () -> sendText(current, recentHistory.get(0), false)));
            }
        }
        // Linux distros: proot-distro (no root) and chroot-distro (root). Risky commands are only typed.
        if (current != null) {
            boolean prootInstalled = new File(TermuxConstants.TERMUX_BIN_PREFIX_DIR, ProotDistro.BINARY).exists();
            for (final ShellAction item : ProotDistro.items(prootInstalled, installedProotContainers())) {
                commands.add(shellCommand(item, current, PaletteCategory.PROOT));
            }
            boolean chrootInstalled = new File(TermuxConstants.TERMUX_BIN_PREFIX_DIR, ChrootDistro.BINARY).exists();
            for (final ShellAction item : ChrootDistro.items(chrootInstalled)) {
                commands.add(shellCommand(item, current, PaletteCategory.CHROOT));
            }
            boolean apiInstalled = new File(TermuxConstants.TERMUX_BIN_PREFIX_DIR, AndroidTools.CLIPBOARD_BINARY).exists();
            for (final ShellAction item : AndroidTools.items(apiInstalled)) {
                commands.add(shellCommand(item, current, PaletteCategory.ANDROID));
            }
        }
        addClipboardCommands(commands, view, current);
        addStorageCommands(commands, activity, current);
        addDevelopCommands(commands, current);
        addNetworkCommands(commands, current);
        addPowerCommands(commands, current);
        if (current != null) {
            // Bulk catalogs. Large, mostly read-only lists that only earn their space once someone
            // searches for them, so most of these stay out of the default collapsed view.
            for (ShellAction item : TextToolsCatalog.items())
                commands.add(catalogCommand(item, current, PaletteCategory.TEXT));
            for (ShellAction item : RemoteCatalog.items())
                commands.add(catalogCommand(item, current, PaletteCategory.REMOTE));
            for (ShellAction item : AutomationCatalog.items())
                commands.add(catalogCommand(item, current, PaletteCategory.AUTOMATION));
            for (ShellAction item : PackageManagerCatalog.items())
                commands.add(catalogCommand(item, current, PaletteCategory.PACKAGES));
            // The browsable list. Reading it needs no shell; the actions it offers type commands
            // into the session rather than running them.
            // Security tooling. Grouped by what you are trying to do rather than by tool, because
            // the question is "how do I look at this thing", not "which package do I install".
            for (SecurityToolsCatalog.Group group : SecurityToolsCatalog.Group.values()) {
                for (ShellAction item : SecurityToolsCatalog.items(group))
                    commands.add(catalogCommand(item, current, categoryKeyFor(group)));
            }
            commands.add(new Command("Browse installed packages",
                "search, install, remove", PaletteCategory.PACKAGES,
                () -> PackageManagerDialog.show(activity, current)));
            for (ShellAction item : MaintenanceCatalog.items())
                commands.add(catalogCommand(item, current, PaletteCategory.MAINTENANCE));
            // Termux:API needs the package and the companion app, which install separately.
            boolean apiInstalled = new File(TermuxConstants.TERMUX_BIN_PREFIX_DIR, TermuxApiCatalog.BINARY).exists();
            for (ShellAction item : TermuxApiCatalog.items(apiInstalled, true))
                commands.add(catalogCommand(item, current, PaletteCategory.API));
        }
        assertCategoriesDeclared(commands);
        commands.add(new Command("Settings", "", PaletteCategory.APP, () -> activity.startActivity(new Intent(activity, SettingsActivity.class))));
        commands.add(new Command("Help", "", PaletteCategory.APP, () -> activity.startActivity(new Intent(activity, HelpActivity.class))));
        return groupUnderHeaders(commands);
    }

    /**
     * Put each category's commands directly after its header. They are built in code order, with
     * every header first, so without this an expanded category's commands land after the last
     * header, out of sight below the fold. The sort is stable, so each group keeps its own order.
     */
    private static List<Command> groupUnderHeaders(List<Command> commands) {
        Map<String, List<Command>> groups = new java.util.LinkedHashMap<>();
        for (Command command : commands) {
            if (command.category) groups.put(command.categoryKey, new ArrayList<Command>());
        }
        for (Command command : commands) {
            groups.get(command.categoryKey).add(command);
        }
        List<Command> grouped = new ArrayList<>(commands.size());
        for (Map.Entry<String, List<Command>> group : groups.entrySet()) {
            for (Command command : group.getValue()) if (command.category) grouped.add(command);
            for (Command command : group.getValue()) if (!command.category) grouped.add(command);
        }
        return grouped;
    }
}
