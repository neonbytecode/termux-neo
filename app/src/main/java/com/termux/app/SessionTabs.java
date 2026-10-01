package com.termux.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.graphics.drawable.GradientDrawable;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import com.termux.R;
import com.termux.app.terminal.TermuxTerminalSessionActivityClient;
import com.termux.shared.termux.shell.command.runner.terminal.TermuxSession;
import com.termux.terminal.TerminalSession;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * A tab strip above the terminal, one tab per session plus a "+" tab, with a status readout
 * (clock and battery) and a button that opens the {@link CommandPalette}. The strip is always
 * visible while a session exists.
 */
public final class SessionTabs {

    private static final int MAX_LABEL_LENGTH = 16;

    private SessionTabs() {}

    /**
     * The visible tab text: the ordinal then the session name, truncated to fit a narrow strip.
     */
    public static String label(TerminalSession session, int index) {
        return (index + 1) + " " + name(session);
    }

    /**
     * The session name on its own, without the ordinal.
     *
     * <p>Kept separate from {@link #label} because the spoken form adds its own ordinal, and
     * reusing the visible label there made TalkBack read "Session 1, 1 shell".
     */
    public static String name(TerminalSession session) {
        return name(session.mSessionName, session.getTitle());
    }

    /** The name part of a tab label, from the two things that can supply it. */
    static String name(String sessionName, String title) {
        String name = sessionName;
        if (name == null || name.isEmpty()) name = title;
        if (name == null || name.isEmpty()) name = "shell";
        if (name.length() > MAX_LABEL_LENGTH) name = name.substring(0, MAX_LABEL_LENGTH - 1) + "…";
        return name;
    }

    public static void update(final TermuxActivity activity) {
        HorizontalScrollView scroll = activity.findViewById(R.id.session_tabs_scroll);
        LinearLayout tabs = activity.findViewById(R.id.session_tabs);
        View bar = activity.findViewById(R.id.session_tabs_bar);
        if (scroll == null || tabs == null || bar == null) return;

        TermuxService service = activity.getTermuxService();
        List<TermuxSession> sessions = service == null ? null : service.getTermuxSessions();
        if (sessions == null || sessions.isEmpty()) {
            tabs.removeAllViews();
            bar.setVisibility(View.GONE);
            stopStatus(activity);
            return;
        }
        if (!NeoPreferences.tabsEnabled(activity)) {
            tabs.removeAllViews();
            bar.setVisibility(View.GONE);
            stopStatus(activity);
            return;
        }
        bar.setVisibility(View.VISIBLE);

        final TermuxTerminalSessionActivityClient client = activity.getTermuxTerminalSessionClient();
        if (client == null) return;
        final TerminalSession current = activity.getCurrentSession();
        final int text = activity.getChromeText();
        final int accent = activity.getChromeAccent();
        final float density = activity.getResources().getDisplayMetrics().density;
        NeoUiDesign design = NeoUiDesign.current(activity);
        if (design.rounded) {
            GradientDrawable glass = new GradientDrawable();
            glass.setColor(ColorUtils.setAlphaComponent(activity.getChromeSurface(), 0xe8));
            glass.setCornerRadius(NeoTokens.dp(activity.getResources(), design.cornerDp));
            glass.setStroke(NeoTokens.dp(activity.getResources(), 1), ColorUtils.setAlphaComponent(accent, 0x55));
            bar.setBackground(glass);
        } else {
            bar.setBackgroundColor(activity.getChromeSurface());
        }
        tabs.removeAllViews();
        View selectedTab = null;

        for (int i = 0; i < sessions.size(); i++) {
            final TerminalSession session = sessions.get(i).getTerminalSession();
            if (session == null) continue;
            boolean selected = session == current;
            String label = label(session, i);
            // The spoken form carries the ordinal itself, so it gets the bare name.
            String spokenName = name(session);
            TextView tab = newTab(activity, label, selected ? accent : text, selected, accent, density);
            // TalkBack reads the label, so the ordinal and the running/selected state are appended.
            tab.setContentDescription(activity.getString(
                selected ? R.string.session_tab_selected : R.string.session_tab_description, i + 1, spokenName));
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                tab.setStateDescription(session.isRunning() ? "Running" : "Finished");
            }
            tab.setSelected(selected);
            tab.setOnClickListener(v -> client.setCurrentSession(session));
            tab.setOnLongClickListener(v -> {
                client.renameSession(session);
                return true;
            });
            tabs.addView(tab);
            if (NeoPreferences.reduceMotion(activity)) {
                tab.setAlpha(1f);
            } else {
                tab.setAlpha(0f);
                tab.animate().alpha(1f).setDuration(180L).start();
            }
            if (selected) selectedTab = tab;
        }

        TextView add = newTab(activity, "+", accent, false, accent, density);
        add.setContentDescription(activity.getString(R.string.action_new_session_tab));
        add.setOnClickListener(v -> client.addNewSession(false, null));
        tabs.addView(add);

        updateStatus(activity);
        final View toReveal = selectedTab;
        if (toReveal != null) scroll.post(() -> scroll.smoothScrollTo(Math.max(0, toReveal.getLeft() - toReveal.getWidth()), 0));
    }

    private static final long STATUS_INTERVAL_MS = 30_000L;

    /**
     * The clock and battery ticker for each activity.
     *
     * <p>Keyed on the activity, and every reference the ticker holds is weak, so the entry can
     * never keep a destroyed activity alive. Entries are also dropped explicitly in
     * {@link #stopStatus}, which runs on every {@code onStop}.
     */
    private static final Map<TermuxActivity, StatusTicker> TICKERS = new WeakHashMap<>();

    private static final class StatusTicker implements Runnable {

        private final WeakReference<TermuxActivity> activityRef;

        StatusTicker(TermuxActivity activity) {
            activityRef = new WeakReference<>(activity);
        }

        @Override
        public void run() {
            final TermuxActivity activity = activityRef.get();
            if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
            final TextView status = activity.findViewById(R.id.session_status);
            if (status == null) return;
            applyStatus(activity, status);
            status.postDelayed(this, STATUS_INTERVAL_MS);
        }
    }

    /** Repaint the strip's status area and the palette button. Does not arm the ticker. */
    public static void updateStatus(final TermuxActivity activity) {
        final TextView status = activity.findViewById(R.id.session_status);
        if (status == null) return;
        status.setVisibility(NeoPreferences.hudEnabled(activity) ? View.VISIBLE : View.GONE);
        status.setTextColor(activity.getChromeAccent());

        TextView palette = activity.findViewById(R.id.session_palette_button);
        if (palette != null) {
            float density = activity.getResources().getDisplayMetrics().density;
            palette.setTextColor(activity.getChromeAccent());
            if (NeoUiDesign.isRounded(activity)) {
                GradientDrawable glass = new GradientDrawable();
                glass.setColor(ColorUtils.setAlphaComponent(activity.getChromeAccent(), 0x28));
                glass.setCornerRadius(NeoUiDesign.current(activity).cornerDp * density);
                glass.setStroke(Math.max(1, Math.round(density)), ColorUtils.setAlphaComponent(activity.getChromeAccent(), 0x88));
                palette.setBackground(glass);
            } else {
                palette.setBackground(new ChamferDrawable(0, ColorUtils.setAlphaComponent(activity.getChromeAccent(), 0x88), density, 6 * density));
            }
            palette.setOnClickListener(v -> CommandPalette.show(activity));
        }
    }

    /**
     * Refresh the status area and (re)arm the ticker. Call from {@code onStart}; while the
     * activity is stopped only the repaint happens, so a service callback cannot restart the
     * ticker on a backgrounded activity.
     */
    public static void startStatus(final TermuxActivity activity) {
        final TextView status = activity.findViewById(R.id.session_status);
        if (status == null) return;
        updateStatus(activity);
        stopStatus(activity);

        StatusTicker ticker = new StatusTicker(activity);
        TICKERS.put(activity, ticker);
        ticker.run();
    }

    /** Stop the ticker. Safe to call when none is running. */
    public static void stopStatus(TermuxActivity activity) {
        StatusTicker ticker = TICKERS.remove(activity);
        if (ticker == null) return;
        TextView status = activity.findViewById(R.id.session_status);
        if (status != null) status.removeCallbacks(ticker);
    }

    /** Set both the visible status text and its spoken form, so TalkBack gets the battery too. */
    private static void applyStatus(TermuxActivity activity, TextView status) {
        java.util.Calendar now = java.util.Calendar.getInstance();
        int hour = now.get(java.util.Calendar.HOUR_OF_DAY), minute = now.get(java.util.Calendar.MINUTE);
        int percent = -1;
        boolean charging = false;
        android.content.Intent battery = activity.registerReceiver(null,
            new android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED));
        if (battery != null) {
            percent = StatusText.percent(battery.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1),
                battery.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, -1));
            int state = battery.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1);
            charging = state == android.os.BatteryManager.BATTERY_STATUS_CHARGING
                || state == android.os.BatteryManager.BATTERY_STATUS_FULL;
        }
        status.setText(StatusText.format(hour, minute, percent, charging));
        status.setContentDescription(activity.getString(R.string.session_status_description,
            String.format(java.util.Locale.getDefault(), "%02d:%02d", hour, minute), percent));
    }

    private static TextView newTab(TermuxActivity activity, String label, int color, boolean selected, int accent, float density) {
        TextView tab = new TextView(activity);
        tab.setText(label);
        tab.setTextColor(color);
        NeoWindowClass.Size window = NeoWindowClass.width(
            Math.round(activity.getResources().getDisplayMetrics().widthPixels / density));
        tab.setTextSize(window == NeoWindowClass.Size.COMPACT ? 12 : 13);
        tab.setSingleLine(true);
        tab.setGravity(Gravity.CENTER);
        int h = Math.round(12 * density), v = Math.round(6 * density);
        tab.setPadding(h, v, h, v);
        tab.setMinHeight(NeoTokens.dp(activity.getResources(), NeoTokens.MIN_TOUCH_TARGET_DP));
        // Height was already floored, so a short tab like "+" was only 32dp wide. A min width keeps
        // every tab, and the add button, at a reliably hittable size.
        tab.setMinWidth(NeoTokens.dp(activity.getResources(), NeoTokens.MIN_TOUCH_TARGET_DP));

        tab.setAllCaps(true);
        tab.setLetterSpacing(0.08f);
        tab.setTypeface(android.graphics.Typeface.MONOSPACE, selected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        if (NeoUiDesign.isRounded(activity)) {
            GradientDrawable glass = new GradientDrawable();
            glass.setColor(ColorUtils.setAlphaComponent(accent, selected ? 0x38 : 0x16));
            glass.setCornerRadius(NeoUiDesign.current(activity).cornerDp * density);
            glass.setStroke(Math.max(1, Math.round(density)), ColorUtils.setAlphaComponent(accent, selected ? 0xb0 : 0x55));
            tab.setBackground(glass);
        } else {
            float glow = NeoPreferences.glowEnabled(activity) ? NeoTokens.TAB_GLOW_RADIUS_DP * density : 0f;
            float scanlines = NeoPreferences.scanlinesEnabled(activity) ? NeoTokens.TAB_SCANLINE_PERIOD_DP * density : 0f;
            tab.setBackground(selected
                ? new ChamferDrawable(ColorUtils.setAlphaComponent(accent, 0x24), accent, density, NeoTokens.TAB_CHAMFER_DP * density, glow, scanlines)
                : new ChamferDrawable(0, ColorUtils.setAlphaComponent(accent, 0x55), density, 7 * density));
        }

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(Math.round(4 * density), 0, Math.round(4 * density), 0);
        tab.setLayoutParams(params);
        return tab;
    }
}
