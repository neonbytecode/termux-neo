package com.termux.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import com.termux.R;
import com.termux.app.terminal.TermuxTerminalSessionActivityClient;
import com.termux.shared.termux.shell.command.runner.terminal.TermuxSession;
import com.termux.terminal.TerminalSession;

import java.util.List;

/** A scrollable tab strip above the terminal. Shown only when there are two or more sessions. */
public final class SessionTabs {

    private static final int MAX_LABEL_LENGTH = 16;

    private SessionTabs() {}

    public static String label(TerminalSession session, int index) {
        String name = session.mSessionName;
        if (name == null || name.isEmpty()) name = session.getTitle();
        if (name == null || name.isEmpty()) name = "shell";
        if (name.length() > MAX_LABEL_LENGTH) name = name.substring(0, MAX_LABEL_LENGTH - 1) + "…";
        return (index + 1) + " " + name;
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
            updateStatus(activity);
            return;
        }

        final TermuxTerminalSessionActivityClient client = activity.getTermuxTerminalSessionClient();
        final TerminalSession current = activity.getCurrentSession();
        final int text = activity.getChromeText();
        final int accent = activity.getChromeAccent();
        final float density = activity.getResources().getDisplayMetrics().density;

        bar.setBackgroundColor(activity.getChromeSurface());
        tabs.removeAllViews();
        View selectedTab = null;

        for (int i = 0; i < sessions.size(); i++) {
            final TerminalSession session = sessions.get(i).getTerminalSession();
            boolean selected = session == current;
            TextView tab = newTab(activity, label(session, i), selected ? accent : text, selected, accent, density);
            tab.setOnClickListener(v -> client.setCurrentSession(session));
            tab.setOnLongClickListener(v -> {
                client.renameSession(session);
                return true;
            });
            tabs.addView(tab);
            if (selected) selectedTab = tab;
        }

        TextView add = newTab(activity, "+", accent, false, accent, density);
        add.setOnClickListener(v -> client.addNewSession(false, null));
        tabs.addView(add);

        updateStatus(activity);
        final View toReveal = selectedTab;
        if (toReveal != null) scroll.post(() -> scroll.smoothScrollTo(Math.max(0, toReveal.getLeft() - toReveal.getWidth()), 0));
    }

    private static final long STATUS_INTERVAL_MS = 30_000L;

    private static final java.util.WeakHashMap<TextView, Runnable> TICKERS = new java.util.WeakHashMap<>();

    /** Refresh the clock and battery text now, and keep refreshing it until {@link #stopStatus}. */
    public static void updateStatus(final TermuxActivity activity) {
        final TextView status = activity.findViewById(R.id.session_status);
        if (status == null) return;
        status.setTextColor(activity.getChromeAccent());

        TextView palette = activity.findViewById(R.id.session_palette_button);
        if (palette != null) {
            float density = activity.getResources().getDisplayMetrics().density;
            palette.setTextColor(activity.getChromeAccent());
            palette.setBackground(new ChamferDrawable(0, ColorUtils.setAlphaComponent(activity.getChromeAccent(), NeoTokens.ALPHA_ACCENT_LINE), density, 6 * density));
            palette.setOnClickListener(v -> CommandPalette.show(activity));
        }

        Runnable previous = TICKERS.remove(status);
        if (previous != null) status.removeCallbacks(previous);

        Runnable tick = new Runnable() {
            @Override
            public void run() {
                status.setText(currentStatus(activity));
                status.postDelayed(this, STATUS_INTERVAL_MS);
            }
        };
        TICKERS.put(status, tick);
        tick.run();
    }

    public static void stopStatus(TermuxActivity activity) {
        TextView status = activity.findViewById(R.id.session_status);
        if (status == null) return;
        Runnable tick = TICKERS.remove(status);
        if (tick != null) status.removeCallbacks(tick);
    }

    private static String currentStatus(TermuxActivity activity) {
        java.util.Calendar now = java.util.Calendar.getInstance();
        android.content.Intent battery = activity.registerReceiver(null,
            new android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED));
        int percent = -1;
        boolean charging = false;
        if (battery != null) {
            percent = StatusText.percent(battery.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1),
                battery.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, -1));
            int state = battery.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1);
            charging = state == android.os.BatteryManager.BATTERY_STATUS_CHARGING
                || state == android.os.BatteryManager.BATTERY_STATUS_FULL;
        }
        return StatusText.format(now.get(java.util.Calendar.HOUR_OF_DAY), now.get(java.util.Calendar.MINUTE), percent, charging);
    }

    private static TextView newTab(TermuxActivity activity, String label, int color, boolean selected, int accent, float density) {
        TextView tab = new TextView(activity);
        tab.setText(label);
        tab.setTextColor(color);
        tab.setTextSize(13);
        tab.setSingleLine(true);
        tab.setGravity(Gravity.CENTER);
        int h = NeoTokens.dp(activity.getResources(), NeoTokens.TAB_HORIZONTAL_PADDING_DP);
        int v = NeoTokens.dp(activity.getResources(), NeoTokens.TAB_VERTICAL_PADDING_DP);
        tab.setPadding(h, v, h, v);

        tab.setAllCaps(true);
        tab.setLetterSpacing(0.08f);
        tab.setTypeface(android.graphics.Typeface.MONOSPACE, selected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        tab.setBackground(selected
            ? new ChamferDrawable(ColorUtils.setAlphaComponent(accent, NeoTokens.ALPHA_SELECTED_TAB), accent, density,
                NeoTokens.TAB_CHAMFER_DP * density, NeoTokens.TAB_INNER_CHAMFER_DP * density,
                NeoTokens.TAB_ACCENT_CHAMFER_DP * density)
            : new ChamferDrawable(0, ColorUtils.setAlphaComponent(accent, NeoTokens.ALPHA_TAB_BORDER), density,
                NeoTokens.TAB_CHAMFER_DP * density));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        int margin = NeoTokens.dp(activity.getResources(), NeoTokens.TAB_MARGIN_DP);
        params.setMargins(margin, 0, margin, 0);
        tab.setLayoutParams(params);
        return tab;
    }
}
