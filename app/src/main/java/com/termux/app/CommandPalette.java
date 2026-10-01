package com.termux.app;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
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
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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
        /** Shell history is not tracked as usage: it would bloat the preferences. */
        final boolean trackUsage;

        Command(String title, String hint, Runnable action) {
            this(title, title, hint, false, true, action);
        }

        Command(String id, String title, String hint, boolean hiddenWhenEmpty, boolean trackUsage, Runnable action) {
            this.entry = new PaletteSearch.Entry(id, title, hiddenWhenEmpty);
            this.title = title;
            this.hint = hint;
            this.trackUsage = trackUsage;
            this.action = action;
        }
    }

    private CommandPalette() {}

    public static void show(final TermuxActivity activity) {
        final List<Command> all = buildCommands(activity);
        final PaletteStore store = new PaletteStore(activity);
        final Map<String, PaletteSearch.Usage> usage = store.load();
        final List<Command> shown = new ArrayList<>();
        refresh(all, shown, "", usage);

        final int surface = activity.getChromeSurface();
        final int text = activity.getChromeText();
        final int accent = activity.getChromeAccent();
        final float density = activity.getResources().getDisplayMetrics().density;

        final Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(12 * density);
        root.setPadding(pad, pad, pad, pad);
        GradientDrawable background = new GradientDrawable();
        background.setColor(surface);
        background.setCornerRadius(16 * density);
        background.setStroke(Math.round(1.5f * density), accent);
        root.setBackground(background);

        final EditText input = new EditText(activity);
        input.setHint("Type a command…");
        input.setSingleLine(true);
        input.setTextColor(text);
        input.setHintTextColor(androidx.core.graphics.ColorUtils.setAlphaComponent(text, 0x80));
        input.setBackgroundColor(Color.TRANSPARENT);
        input.setTextSize(18);
        input.setPadding(pad, pad, pad, pad);
        root.addView(input, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View divider = new View(activity);
        divider.setBackgroundColor(androidx.core.graphics.ColorUtils.setAlphaComponent(accent, 0x66));
        root.addView(divider, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.round(density)));

        final ListView list = new ListView(activity);
        list.setDivider(null);
        final ArrayAdapter<Command> adapter = new ArrayAdapter<Command>(activity, 0, shown) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                LinearLayout row = new LinearLayout(activity);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(pad, pad, pad, pad);
                Command command = getItem(position);

                TextView title = new TextView(activity);
                title.setText(command.title);
                title.setTextColor(text);
                title.setTextSize(16);
                row.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                if (!command.hint.isEmpty()) {
                    TextView hint = new TextView(activity);
                    hint.setText(command.hint);
                    hint.setTextColor(accent);
                    hint.setTextSize(12);
                    row.addView(hint);
                }
                return row;
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> {
            run(dialog, store, adapter.getItem(position));
        });
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                refresh(all, shown, s.toString(), usage);
                adapter.notifyDataSetChanged();
            }
        });
        // Enter runs the top match.
        input.setOnEditorActionListener((v, actionId, event) -> {
            if (!shown.isEmpty()) run(dialog, store, shown.get(0));
            return true;
        });

        dialog.setContentView(root);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            window.setLayout(Math.round(activity.getResources().getDisplayMetrics().widthPixels * 0.92f),
                Math.round(activity.getResources().getDisplayMetrics().heightPixels * 0.6f));
            window.setGravity(Gravity.TOP);
            WindowManager.LayoutParams params = window.getAttributes();
            params.y = Math.round(72 * density);
            window.setAttributes(params);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }
        dialog.show();
        input.requestFocus();
    }

    private static void run(Dialog dialog, PaletteStore store, Command command) {
        dialog.dismiss();
        if (command == null) return;
        if (command.trackUsage) store.record(command.entry.id);
        command.action.run();
    }

    private static void refresh(List<Command> all, List<Command> out, String query, Map<String, PaletteSearch.Usage> usage) {
        List<PaletteSearch.Entry> entries = new ArrayList<>(all.size());
        for (Command command : all) entries.add(command.entry);
        out.clear();
        for (int index : PaletteSearch.search(entries, query, usage)) out.add(all.get(index));
    }

    private static String readTail(File file, int maxBytes) {
        try {
            if (!file.isFile()) return "";
            byte[] bytes = Files.readAllBytes(file.toPath());
            int start = Math.max(0, bytes.length - maxBytes);
            return new String(bytes, start, bytes.length - start, StandardCharsets.UTF_8);
        } catch (java.io.IOException | OutOfMemoryError e) {
            return "";
        }
    }

    /** Send text to the session as if typed; {@code enter} also presses Enter. */
    private static void sendText(TerminalSession session, String text, boolean enter) {
        if (session == null) return;
        byte[] bytes = (enter ? text + "\r" : text).getBytes(StandardCharsets.UTF_8);
        session.write(bytes, 0, bytes.length);
    }

    private static List<Command> buildCommands(final TermuxActivity activity) {
        final List<Command> commands = new ArrayList<>();
        final TermuxTerminalSessionActivityClient sessions = activity.getTermuxTerminalSessionClient();
        final TermuxTerminalViewClient view = activity.getTermuxTerminalViewClient();
        final TerminalSession current = activity.getCurrentSession();

        commands.add(new Command("New session", "Ctrl+Alt+C", () -> sessions.addNewSession(false, null)));
        commands.add(new Command("New failsafe session", "", () -> sessions.addNewSession(true, null)));
        commands.add(new Command("Next session", "Ctrl+Alt+N", () -> sessions.switchToSession(true)));
        commands.add(new Command("Previous session", "Ctrl+Alt+P", () -> sessions.switchToSession(false)));
        if (current != null)
            commands.add(new Command("Rename session", "Ctrl+Alt+R", () -> sessions.renameSession(current)));

        if (activity.getTermuxService() != null) {
            List<TermuxSession> running = activity.getTermuxService().getTermuxSessions();
            for (int i = 0; i < running.size(); i++) {
                final int index = i;
                TerminalSession session = running.get(i).getTerminalSession();
                String name = session.mSessionName == null || session.mSessionName.isEmpty() ? session.getTitle() : session.mSessionName;
                commands.add(new Command("Switch to session [" + (i + 1) + "]" + (name == null || name.isEmpty() ? "" : " " + name),
                    "", () -> sessions.switchToSession(index)));
            }
        }

        commands.add(new Command("Change theme…", "", activity::showThemePicker));
        final boolean promptOn = NeonPrompt.isInstalled();
        commands.add(new Command(promptOn ? "Remove neon prompt" : "Install neon prompt", "~/.bashrc", () -> {
            String error = NeonPrompt.setInstalled(!promptOn);
            activity.showToast(error != null ? error
                : (promptOn ? "Neon prompt removed. Open a new session." : "Neon prompt installed. Open a new session."), true);
        }));
        commands.add(new Command("Toggle keyboard", "Ctrl+Alt+K", view::onToggleSoftKeyboardRequest));
        commands.add(new Command("Increase font size", "Ctrl+Alt++", () -> view.changeFontSize(true)));
        commands.add(new Command("Decrease font size", "Ctrl+Alt+-", () -> view.changeFontSize(false)));
        commands.add(new Command("Select URL", "Ctrl+Alt+U", view::showUrlSelection));
        commands.add(new Command("Share transcript", "", view::shareSessionTranscript));
        commands.add(new Command("Toggle keep screen on", "", activity::toggleKeepScreenOn));
        if (current != null) {
            commands.add(new Command("Reset terminal", "", () -> activity.onResetTerminalSession(current)));
            commands.add(new Command("Kill process", "", () -> activity.showKillSessionDialog(current)));
        }
        commands.add(new Command("Open session drawer", "Ctrl+Alt+→", () -> activity.getDrawer().openDrawer(Gravity.START)));
        // User snippets (~/.termux/snippets) and an "edit" entry to create/change them.
        File snippetsFile = new File(TermuxConstants.TERMUX_HOME_DIR, ".termux/snippets");
        for (PaletteSources.Snippet snippet : PaletteSources.parseSnippets(readTail(snippetsFile, 64 * 1024))) {
            commands.add(new Command("snip:" + snippet.name, snippet.name, snippet.run ? "snippet" : "snippet ⏎",
                false, true, () -> sendText(current, snippet.command, snippet.run)));
        }
        if (current != null) {
            commands.add(new Command("Edit snippets", "~/.termux/snippets",
                () -> sendText(current, "mkdir -p ~/.termux && ${EDITOR:-nano} ~/.termux/snippets", true)));

            // Shell history is searchable but hidden until you type, and is typed (not run) so you can edit it.
            File history = new File(TermuxConstants.TERMUX_HOME_DIR, ".bash_history");
            for (String line : PaletteSources.parseHistory(readTail(history, PaletteSources.MAX_HISTORY_BYTES), PaletteSources.HISTORY_LIMIT)) {
                String title = "$ " + (line.length() > 80 ? line.substring(0, 79) + "…" : line);
                commands.add(new Command("hist:" + line, title, "history", true, false, () -> sendText(current, line, false)));
            }
        }
        commands.add(new Command("Settings", "", () -> activity.startActivity(new Intent(activity, SettingsActivity.class))));
        commands.add(new Command("Help", "", () -> activity.startActivity(new Intent(activity, HelpActivity.class))));
        return commands;
    }
}
