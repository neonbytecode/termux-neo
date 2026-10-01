package com.termux.app;

import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;

import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.termux.R;
import com.termux.app.terminal.TermuxSessionsListViewController;

/** Owns Termux Neo's non-terminal chrome colours and their application to the activity. */
public final class ChromeController {
    private final TermuxActivity activity;
    private int text;
    private int accent;
    private int error;
    private int surface;
    private NeoDesignScheme scheme;

    public ChromeController(TermuxActivity activity) { this.activity = activity; }

    public int text() { return text != 0 ? text : ContextCompat.getColor(activity, R.color.neo_text); }
    public int accent() { return accent != 0 ? accent : ContextCompat.getColor(activity, R.color.neo_accent); }
    public int surface() { return surface != 0 ? surface : ContextCompat.getColor(activity, R.color.neo_surface); }
    public int error() { return error != 0 ? error : ContextCompat.getColor(activity, R.color.neo_error); }
    public NeoDesignScheme scheme() {
        if (scheme == null) {
            scheme = NeoDesignScheme.resolve(NeoUiDesign.current(activity),
                ContextCompat.getColor(activity, R.color.neo_bg), ContextCompat.getColor(activity, R.color.neo_text),
                ContextCompat.getColor(activity, R.color.neo_accent), ContextCompat.getColor(activity, R.color.neo_accent2),
                ContextCompat.getColor(activity, R.color.neo_error));
        }
        return scheme;
    }

    /** Applies the selected UI design independently from the terminal's ANSI color palette. */
    public void apply() {
        if (activity.getTermuxTerminalSessionClient() == null) return;
        NeoUiDesign design = NeoUiDesign.current(activity);
        scheme = NeoDesignScheme.fromResources(activity, design);
        text = scheme.text;
        accent = scheme.accent;
        error = scheme.error;
        surface = scheme.surface;
        boolean lightBackground = NeoDesignScheme.contrast(0xff000000, scheme.background)
            > NeoDesignScheme.contrast(0xffffffff, scheme.background);
        activity.getWindow().setStatusBarColor(scheme.background);
        activity.getWindow().setNavigationBarColor(scheme.background);
        WindowInsetsControllerCompat insets = WindowCompat.getInsetsController(
            activity.getWindow(), activity.getWindow().getDecorView());
        insets.setAppearanceLightStatusBars(lightBackground);
        insets.setAppearanceLightNavigationBars(lightBackground);

        View drawer = activity.findViewById(R.id.left_drawer);
        if (drawer != null) {
            drawer.setBackground(NeoSurfaceFactory.panel(activity, scheme));
            float density = activity.getResources().getDisplayMetrics().density;
            int widthDp = Math.round(activity.getResources().getDisplayMetrics().widthPixels / density);
            NeoWindowClass.Size window = NeoWindowClass.width(widthDp);
            int drawerDp = window == NeoWindowClass.Size.COMPACT ? Math.min(300, Math.round(widthDp * 0.86f))
                : window == NeoWindowClass.Size.MEDIUM ? 320 : 360;
            ViewGroup.LayoutParams params = drawer.getLayoutParams();
            if (params != null && params.width != NeoTokens.dp(activity.getResources(), drawerDp)) {
                params.width = NeoTokens.dp(activity.getResources(), drawerDp);
                drawer.setLayoutParams(params);
            }
        }
        View commandFab = activity.findViewById(R.id.command_fab);
        if (commandFab != null) {
            commandFab.setBackground(NeoSurfaceFactory.interactive(activity, scheme, true));
            if (commandFab instanceof android.widget.TextView) {
                ((android.widget.TextView) commandFab).setTextColor(scheme.accent);
            }
            commandFab.setElevation(NeoEffects.reduced(activity) ? 0f : NeoTokens.dp(activity.getResources(), design.glass ? 8 : 4));
            commandFab.setOnClickListener(v -> CommandPalette.show(activity));
        }
        ImageButton settings = activity.findViewById(R.id.settings_button);
        if (settings != null) settings.setColorFilter(scheme.accent);
        for (int id : new int[]{R.id.toggle_keyboard_button, R.id.new_session_button}) {
            Button button = activity.findViewById(id);
            if (button != null) {
                button.setTextColor(scheme.accent);
                button.setBackground(NeoSurfaceFactory.interactive(activity, scheme, false));
            }
        }

        View pager = activity.findViewById(R.id.terminal_toolbar_view_pager);
        if (pager != null) {
            LayerDrawable toolbar = new LayerDrawable(new Drawable[]{
                NeoSurfaceFactory.panel(activity, scheme), new ColorDrawable(scheme.accent)});
            if (android.os.Build.VERSION.SDK_INT >= 23) {
                toolbar.setLayerGravity(1, Gravity.TOP);
                toolbar.setLayerHeight(1, NeoTokens.dp(activity.getResources(), NeoTokens.TOOLBAR_ACCENT_LINE_DP));
            }
            pager.setBackground(toolbar);
        }

        if (activity.getExtraKeysView() != null) {
            activity.getExtraKeysView().setButtonColors(scheme.text, scheme.accent2, scheme.surface, scheme.raised);
            if (activity.getTermuxTerminalExtraKeys() != null
                && activity.getTermuxTerminalExtraKeys().getExtraKeysInfo() != null) {
                activity.getExtraKeysView().reload(activity.getTermuxTerminalExtraKeys().getExtraKeysInfo(),
                    activity.getTerminalToolbarDefaultHeight());
            }
        }
        TermuxSessionsListViewController sessions = activity.getTermuxSessionListViewController();
        if (sessions != null) sessions.notifyDataSetChanged();
        SessionTabs.update(activity);
    }

}
