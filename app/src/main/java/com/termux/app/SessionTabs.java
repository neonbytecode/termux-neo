package com.termux.app;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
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
        if (scroll == null || tabs == null) return;

        TermuxService service = activity.getTermuxService();
        List<TermuxSession> sessions = service == null ? null : service.getTermuxSessions();
        if (sessions == null || sessions.size() < 2) {
            scroll.setVisibility(View.GONE);
            tabs.removeAllViews();
            return;
        }

        final TermuxTerminalSessionActivityClient client = activity.getTermuxTerminalSessionClient();
        final TerminalSession current = activity.getCurrentSession();
        final int text = activity.getChromeText();
        final int accent = activity.getChromeAccent();
        final float density = activity.getResources().getDisplayMetrics().density;

        scroll.setBackgroundColor(activity.getChromeSurface());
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

        scroll.setVisibility(View.VISIBLE);
        final View toReveal = selectedTab;
        if (toReveal != null) scroll.post(() -> scroll.smoothScrollTo(Math.max(0, toReveal.getLeft() - toReveal.getWidth()), 0));
    }

    private static TextView newTab(TermuxActivity activity, String label, int color, boolean selected, int accent, float density) {
        TextView tab = new TextView(activity);
        tab.setText(label);
        tab.setTextColor(color);
        tab.setTextSize(13);
        tab.setSingleLine(true);
        tab.setGravity(Gravity.CENTER);
        int h = Math.round(12 * density), v = Math.round(6 * density);
        tab.setPadding(h, v, h, v);

        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(14 * density);
        if (selected) {
            background.setColor(ColorUtils.setAlphaComponent(accent, 0x24));
            background.setStroke(Math.round(density), accent);
        } else {
            background.setColor(Color.TRANSPARENT);
        }
        tab.setBackground(background);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(Math.round(4 * density), 0, Math.round(4 * density), 0);
        tab.setLayoutParams(params);
        return tab;
    }
}
