package com.termux.app;

import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.termux.R;
import com.termux.app.terminal.TermuxSessionsListViewController;
import com.termux.terminal.TerminalColors;
import com.termux.terminal.TerminalThemes;

/** Owns Termux Neo's non-terminal chrome colours and their application to the activity. */
public final class ChromeController {
    private final TermuxActivity activity;
    private int text;
    private int accent;
    private int error;
    private int surface;

    public ChromeController(TermuxActivity activity) { this.activity = activity; }

    public int text() { return text != 0 ? text : ContextCompat.getColor(activity, R.color.neo_text); }
    public int accent() { return accent != 0 ? accent : ContextCompat.getColor(activity, R.color.neo_accent); }
    public int surface() { return surface != 0 ? surface : ContextCompat.getColor(activity, R.color.neo_surface); }
    public int error() { return error != 0 ? error : ContextCompat.getColor(activity, R.color.neo_error); }

    /** Applies the selected terminal theme to system bars, drawer, toolbar and extra keys. */
    public void apply() {
        if (activity.getTermuxTerminalSessionClient() == null) return;
        String themeName = activity.getTermuxTerminalSessionClient().getSavedThemeName();
        int[] theme = TerminalThemes.colorsFor(themeName);
        int bg, raised, textColor, accentColor, accent2, errorColor;
        if (theme == null) {
            bg = ContextCompat.getColor(activity, R.color.neo_bg);
            surface = ContextCompat.getColor(activity, R.color.neo_surface);
            raised = ContextCompat.getColor(activity, R.color.neo_surface_raised);
            textColor = ContextCompat.getColor(activity, R.color.neo_text);
            accentColor = ContextCompat.getColor(activity, R.color.neo_accent);
            accent2 = ContextCompat.getColor(activity, R.color.neo_accent2);
            errorColor = ContextCompat.getColor(activity, R.color.neo_error);
            text = accent = error = 0;
        } else {
            bg = theme[17];
            textColor = theme[16];
            surface = ColorUtils.blendARGB(bg, textColor, 0.07f);
            raised = ColorUtils.blendARGB(bg, textColor, 0.14f);
            TerminalThemes.Theme named = TerminalThemes.find(themeName);
            accentColor = named != null && named.accent != 0 ? named.accent : theme[4];
            accent2 = named != null && named.accent2 != 0 ? named.accent2 : theme[5];
            errorColor = theme[1];
            text = textColor;
            accent = accentColor;
            error = errorColor;
        }

        boolean lightBackground = TerminalColors.getPerceivedBrightnessOfColor(bg) >= 130;
        NeoUiDesign design = NeoUiDesign.current(activity);
        boolean rounded = design.rounded;
        int chromeSurface = design == NeoUiDesign.NEO
            ? surface
            : ColorUtils.setAlphaComponent(ColorUtils.blendARGB(bg, accentColor, design.surfaceBlend), design.surfaceAlpha);
        int chromeRaised = design == NeoUiDesign.NEO
            ? raised
            : ColorUtils.setAlphaComponent(ColorUtils.blendARGB(bg, textColor, design.surfaceBlend + 0.06f), design.surfaceAlpha);
        activity.getWindow().setStatusBarColor(bg);
        activity.getWindow().setNavigationBarColor(bg);
        WindowInsetsControllerCompat insets = WindowCompat.getInsetsController(
            activity.getWindow(), activity.getWindow().getDecorView());
        insets.setAppearanceLightStatusBars(lightBackground);
        insets.setAppearanceLightNavigationBars(lightBackground);

        View drawer = activity.findViewById(R.id.left_drawer);
        if (drawer != null) drawer.setBackground(rounded
            ? glassBackground(chromeSurface, accentColor, design.cornerDp * activity.getResources().getDisplayMetrics().density)
            : new ColorDrawable(surface));
        View commandFab = activity.findViewById(R.id.command_fab);
        if (commandFab != null) {
            if (rounded) {
                GradientDrawable fab = new GradientDrawable();
                fab.setColor(ColorUtils.setAlphaComponent(accentColor, 0x40));
                fab.setCornerRadius(28 * activity.getResources().getDisplayMetrics().density);
                fab.setStroke(NeoTokens.dp(activity.getResources(), 1), ColorUtils.setAlphaComponent(accentColor, 0xaa));
                commandFab.setBackground(fab);
            } else {
                commandFab.setBackground(new ChamferDrawable(ColorUtils.setAlphaComponent(accentColor, 0x26), accentColor,
                    NeoTokens.dp(activity.getResources(), 1), 10 * activity.getResources().getDisplayMetrics().density));
            }
            if (commandFab instanceof android.widget.TextView) {
                ((android.widget.TextView) commandFab).setTextColor(accentColor);
            }
            commandFab.setOnClickListener(v -> CommandPalette.show(activity));
        }
        ImageButton settings = activity.findViewById(R.id.settings_button);
        if (settings != null) settings.setColorFilter(accentColor);
        for (int id : new int[]{R.id.toggle_keyboard_button, R.id.new_session_button}) {
            Button button = activity.findViewById(id);
            if (button != null) button.setTextColor(accentColor);
        }

        View pager = activity.findViewById(R.id.terminal_toolbar_view_pager);
        if (pager != null) {
            LayerDrawable toolbar = new LayerDrawable(new Drawable[]{
                rounded ? glassBackground(chromeSurface, accentColor, design.cornerDp * activity.getResources().getDisplayMetrics().density)
                    : new ColorDrawable(surface), new ColorDrawable(accentColor)});
            if (android.os.Build.VERSION.SDK_INT >= 23) {
                toolbar.setLayerGravity(1, Gravity.TOP);
                toolbar.setLayerHeight(1, NeoTokens.dp(activity.getResources(), NeoTokens.TOOLBAR_ACCENT_LINE_DP));
            }
            pager.setBackground(toolbar);
        }

        if (activity.getExtraKeysView() != null) {
            activity.getExtraKeysView().setButtonColors(textColor, accent2, chromeSurface, chromeRaised);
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

    private Drawable glassBackground(int fill, int accentColor, float radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(radius);
        drawable.setStroke(NeoTokens.dp(activity.getResources(), 1),
            ColorUtils.setAlphaComponent(accentColor, 0x66));
        return drawable;
    }
}
