package com.termux.app;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.termux.terminal.TerminalSession;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * A browsable list of installed packages, with a search box and one-tap commands to install, remove,
 * or inspect.
 *
 * <p>Reading the list needs no shell at all: {@link PackageStore} parses dpkg's status database
 * directly. Acting on a package does need a shell, and the actions here deliberately stop at typing
 * the command into the terminal rather than running it. {@code pkg install} and {@code pkg
 * uninstall} change the system outside the app, ask for their own confirmation, and can leave the
 * prefix broken if something goes wrong halfway. Putting the command on the prompt and leaving the
 * final keypress to the user keeps that decision with the person who owns the device.
 */
public final class PackageManagerDialog {

    /** Matches the command palette so the two panels line up when one replaces the other. */
    private static final int MAX_PANEL_WIDTH_DP = 840;
    private static final float PANEL_HEIGHT_FRACTION = 0.72f;

    private static Dialog dialog;

    private PackageManagerDialog() {}

    public static void dismiss() {
        if (dialog == null) return;
        try {
            dialog.dismiss();
        } finally {
            dialog = null;
        }
    }

    /**
     * Open the manager against the current session.
     *
     * @param session the session commands are typed into; when null the list still opens, but the
     *                footer says a session is needed rather than the rows silently doing nothing
     */
    public static void show(final TermuxActivity activity, final TerminalSession session) {
        dismiss();

        final Context context = activity;
        final NeoDesignScheme scheme = activity.getChromeScheme();
        final float density = activity.getResources().getDisplayMetrics().density;
        final int pad = NeoTokens.dp(activity.getResources(), NeoTokens.PALETTE_PADDING_DP);
        final int text = scheme.text;
        final int muted = scheme.mutedText;

        final Dialog created = new Dialog(context);
        dialog = created;
        created.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, NeoTokens.dp(activity.getResources(), NeoTokens.PALETTE_BOTTOM_PADDING_DP));
        root.setBackground(NeoSurfaceFactory.panel(context, scheme));

        final EditText input = new EditText(context);
        input.setHint("Search packages");
        input.setSingleLine(true);
        input.setTextColor(text);
        input.setHintTextColor(muted);
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            | android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        if (scheme.design.monospace) input.setTypeface(android.graphics.Typeface.MONOSPACE);
        input.setLetterSpacing(scheme.design.letterSpacing);
        input.setContentDescription("Search packages");
        root.addView(input, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final TextView statusLine = new TextView(context);
        statusLine.setTextColor(muted);
        statusLine.setTextSize(12);
        statusLine.setLetterSpacing(scheme.design.letterSpacing);
        statusLine.setPadding(0, NeoTokens.dp(context.getResources(), 6), 0, 0);
        root.addView(statusLine);

        final Rows rows = new Rows(context, scheme, session, muted, text);
        LinearLayout filters = new LinearLayout(context);
        filters.setOrientation(LinearLayout.HORIZONTAL);
        filters.setPadding(0, NeoTokens.dp(context.getResources(), 8), 0,
            NeoTokens.dp(context.getResources(), 6));
        TextView[] filterViews = new TextView[3];
        String[] filterLabels = {"All", "Installed", "Discover"};
        for (int i = 0; i < filterLabels.length; i++) {
            final int mode = i;
            TextView filter = new TextView(context);
            filter.setText(filterLabels[i]);
            filter.setTextSize(13);
            filter.setGravity(Gravity.CENTER);
            filter.setPadding(NeoTokens.dp(context.getResources(), 14),
                NeoTokens.dp(context.getResources(), 9), NeoTokens.dp(context.getResources(), 14),
                NeoTokens.dp(context.getResources(), 9));
            filter.setMinHeight(NeoTokens.dp(context.getResources(), NeoTokens.MIN_TOUCH_TARGET_DP));
            filter.setContentDescription(filterLabels[i] + " packages");
            filter.setOnClickListener(v -> {
                rows.mode = mode;
                for (int j = 0; j < filterViews.length; j++) {
                    filterViews[j].setTextColor(j == mode ? scheme.accent : muted);
                    filterViews[j].setBackground(NeoSurfaceFactory.control(context, scheme, j == mode));
                    filterViews[j].setSelected(j == mode);
                }
                rows.rebuild();
            });
            filterViews[i] = filter;
            LinearLayout.LayoutParams filterParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            filterParams.rightMargin = NeoTokens.dp(context.getResources(), 6);
            filters.addView(filter, filterParams);
        }
        root.addView(filters);
        filterViews[0].performClick();
        final ListView list = new ListView(context);
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setBackgroundColor(Color.TRANSPARENT);
        list.setAdapter(rows);
        root.addView(list, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        final TextView footer = new TextView(context);
        footer.setText(session == null
            ? "Open a session to install or remove packages"
            : "Tap a package to type the command  ·  esc close");
        footer.setTextColor(muted);
        footer.setTextSize(11);
        footer.setLetterSpacing(scheme.design.letterSpacing);
        footer.setPadding(0, NeoTokens.dp(context.getResources(), 8), 0, 0);
        root.addView(footer);

        created.setContentView(root);
        rows.statusLine = statusLine;

        list.setOnItemClickListener((parent, view, position, id) -> {
            Row row = rows.items.get(position);
            if (session == null) {
                Toast.makeText(context, "No session is open", Toast.LENGTH_SHORT).show();
                return;
            }
            // Every action stops at the prompt, so nothing is executed by a tap.
            type(session, row.command, false);
            dismiss();
        });

        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                rows.query = s == null ? "" : s.toString();
                rows.rebuild();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        applyWindow(created, activity, density);
        created.setOnDismissListener(d -> {
            if (dialog == created) dialog = null;
        });
        created.show();
        applyWindow(created, activity, density);
        input.requestFocus();

        PackageStore.load(new PackageStore.Callback() {
            @Override
            public void onLoaded(List<InstalledPackages.Entry> entries) {
                rows.installed = entries;
                rows.rebuild();
            }

            @Override
            public void onFailed(String message) {
                statusLine.setText("Could not read packages: " + message);
                statusLine.setTextColor(scheme.error);
            }
        });
    }

    private static void applyWindow(Dialog dialog, Context context, float density) {
        Window window = dialog.getWindow();
        if (window == null) return;
        android.util.DisplayMetrics metrics = context.getResources().getDisplayMetrics();
        window.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        window.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        WindowManager.LayoutParams params = window.getAttributes();
        params.y = NeoTokens.dp(context.getResources(), NeoTokens.PALETTE_TOP_OFFSET_DP);
        window.setAttributes(params);
        int widthDp = Math.round(metrics.widthPixels / density);
        NeoWindowClass.Size size = NeoWindowClass.width(widthDp);
        float fraction = size == NeoWindowClass.Size.COMPACT ? 0.96f
            : size == NeoWindowClass.Size.MEDIUM ? 0.88f : 0.72f;
        int maxWidth = size == NeoWindowClass.Size.LARGE || size == NeoWindowClass.Size.EXTRA_LARGE
            ? MAX_PANEL_WIDTH_DP : 720;
        int width = Math.min(Math.round(metrics.widthPixels * fraction), Math.round(maxWidth * density));
        window.setLayout(width, Math.round(metrics.heightPixels * PANEL_HEIGHT_FRACTION));
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
            | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }

    private static void type(TerminalSession session, String text, boolean enter) {
        if (session == null) return;
        byte[] bytes = (enter ? text + "\r" : text).getBytes(StandardCharsets.UTF_8);
        session.write(bytes, 0, bytes.length);
    }

    /** One row: what is shown, and the command a tap puts on the prompt. */
    private static final class Row {
        final String title;
        final String subtitle;
        final String command;

        Row(String title, String subtitle, String command) {
            this.title = title;
            this.subtitle = subtitle;
            this.command = command;
        }
    }

    /**
     * Holds the row list and the search query. Kept as a small object rather than a pile of
     * captured locals so that the text watcher and the async load can both ask for a rebuild
     * without having to coordinate on when the load finished.
     */
    private static final class Rows extends BaseAdapter {
        private final Context context;
        private final NeoDesignScheme scheme;
        private final TerminalSession session;
        private final int muted;
        private final int text;
        private final int pad;

        final List<Row> items = new ArrayList<>();
        List<InstalledPackages.Entry> installed = new ArrayList<>();
        String query = "";
        int mode;
        TextView statusLine;

        Rows(Context context, NeoDesignScheme scheme, TerminalSession session, int muted, int text) {
            this.context = context;
            this.scheme = scheme;
            this.session = session;
            this.muted = muted;
            this.text = text;
            this.pad = NeoTokens.dp(context.getResources(), NeoTokens.PALETTE_PADDING_DP);
        }

        void rebuild() {
            items.clear();
            if (installed.isEmpty()) {
                notifyDataSetChanged();
                if (statusLine != null) statusLine.setText("No packages loaded yet");
                return;
            }
            List<InstalledPackages.Entry> found = InstalledPackages.search(installed, query);
            if (mode != 2) {
                for (InstalledPackages.Entry entry : found) {
                    String detail = entry.description;
                    String subtitle = detail.isEmpty() ? entry.subtitle() : detail;
                    String command = entry.essential
                        ? "apt show " + entry.name : "pkg uninstall " + entry.name;
                    items.add(new Row(entry.name, subtitle, command));
                }
            }
            // Offer the common tools that are not installed yet, so the list is also a way to get
            // something installed rather than only a way to see what already is.
            if (mode != 1) {
                List<InstalledPackages.Candidate> missing = InstalledPackages.suggestions(
                    PackageSuggestions.candidates(), installed, query);
                for (InstalledPackages.Candidate candidate : missing) {
                    items.add(new Row(candidate.name, candidate.label, "pkg install " + candidate.name));
                }
            }
            notifyDataSetChanged();
            if (statusLine != null) {
                long totalKb = InstalledPackages.totalSizeKb(installed);
                String size = totalKb >= 1024 * 1024
                    ? (totalKb / (1024 * 1024)) + " GB"
                    : Math.max(1, totalKb / 1024) + " MB";
                statusLine.setText(installed.size() + " installed  ·  " + size + "  ·  "
                    + (mode == 1 ? "remove" : mode == 2 ? "install" : "browse")
                    + (query.isEmpty() ? "" : "  ·  " + items.size() + " shown"));
            }
        }

        @Override
        public int getCount() {
            return items.size();
        }

        @Override
        public Object getItem(int position) {
            return items.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            Row row = items.get(position);
            LinearLayout line = new LinearLayout(context);
            line.setOrientation(LinearLayout.VERTICAL);
            line.setGravity(Gravity.CENTER_VERTICAL);
            int rowPad = NeoTokens.dp(context.getResources(), 12 * scheme.design.densityScale);
            line.setPadding(pad, rowPad, pad, rowPad);
            line.setMinimumHeight(NeoTokens.dp(context.getResources(), NeoTokens.MIN_TOUCH_TARGET_DP));
            line.setBackground(NeoSurfaceFactory.control(context, scheme, false));

            TextView title = new TextView(context);
            title.setText(row.title);
            title.setTextColor(text);
            title.setTextSize(17);
            title.setTypeface(scheme.design.monospace
                ? android.graphics.Typeface.MONOSPACE : android.graphics.Typeface.DEFAULT,
                android.graphics.Typeface.BOLD);
            title.setSingleLine(true);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            line.addView(title);

            if (!row.subtitle.isEmpty()) {
                TextView sub = new TextView(context);
                sub.setText(row.subtitle);
                sub.setTextColor(muted);
                sub.setTextSize(12);
                sub.setSingleLine(true);
                sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
                line.addView(sub);
            }
            // Spell out the consequence, so a screen reader does not announce a bare package name
            // with no hint that tapping it puts a command on the prompt.
            line.setContentDescription(row.title + ", " + row.subtitle
                + ", types: " + row.command);
            return line;
        }
    }
}
