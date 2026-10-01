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
import com.termux.shared.termux.shell.command.runner.terminal.TermuxSession;
import com.termux.terminal.TerminalSession;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Fuzzy-searchable list of app actions. Open with Ctrl+Alt+O or from the long-press menu.
 * Colors come from the activity's chrome colors so it matches the chosen theme.
 */
public final class CommandPalette {

    private static final class Command {
        final String title;
        final String hint;
        final Runnable action;

        Command(String title, String hint, Runnable action) {
            this.title = title;
            this.hint = hint;
            this.action = action;
        }
    }

    private CommandPalette() {}

    public static void show(final TermuxActivity activity) {
        final List<Command> all = buildCommands(activity);
        final List<Command> shown = new ArrayList<>(all);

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
            Command command = adapter.getItem(position);
            dialog.dismiss();
            if (command != null) command.action.run();
        });
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                filter(all, shown, s.toString());
                adapter.notifyDataSetChanged();
            }
        });
        // Enter runs the top match.
        input.setOnEditorActionListener((v, actionId, event) -> {
            if (!shown.isEmpty()) {
                Command command = shown.get(0);
                dialog.dismiss();
                command.action.run();
            }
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

    /** Subsequence match, ranked by how early and how contiguous the match is. */
    static void filter(List<Command> all, List<Command> out, String query) {
        out.clear();
        String needle = query.trim().toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) {
            out.addAll(all);
            return;
        }
        final List<int[]> scored = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            int score = score(all.get(i).title.toLowerCase(Locale.ROOT), needle);
            if (score >= 0) scored.add(new int[]{score, i});
        }
        Collections.sort(scored, (a, b) -> a[0] != b[0] ? Integer.compare(a[0], b[0]) : Integer.compare(a[1], b[1]));
        for (int[] entry : scored) out.add(all.get(entry[1]));
    }

    /** Lower is better; -1 if {@code needle} is not a subsequence of {@code haystack}. */
    static int score(String haystack, String needle) {
        int score = 0;
        int position = 0;
        int previous = -1;
        for (int i = 0; i < needle.length(); i++) {
            int found = haystack.indexOf(needle.charAt(i), position);
            if (found < 0) return -1;
            score += (found - previous - 1) * 2 + (previous < 0 ? found : 0);
            previous = found;
            position = found + 1;
        }
        return score;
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
        commands.add(new Command("Reset terminal", "", () -> activity.onResetTerminalSession(current)));
        commands.add(new Command("Kill process", "", () -> activity.showKillSessionDialog(current)));
        commands.add(new Command("Open session drawer", "Ctrl+Alt+→", () -> activity.getDrawer().openDrawer(Gravity.START)));
        commands.add(new Command("Settings", "", () -> activity.startActivity(new Intent(activity, SettingsActivity.class))));
        commands.add(new Command("Help", "", () -> activity.startActivity(new Intent(activity, HelpActivity.class))));
        return commands;
    }
}
