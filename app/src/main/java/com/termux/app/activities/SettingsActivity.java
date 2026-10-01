package com.termux.app.activities;

import android.content.Context;
import android.os.Bundle;
import android.os.Environment;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

import com.termux.R;
import com.termux.shared.activities.ReportActivity;
import com.termux.shared.file.FileUtils;
import com.termux.shared.models.ReportInfo;
import com.termux.app.models.UserAction;
import com.termux.shared.interact.ShareUtils;
import com.termux.shared.android.PackageUtils;
import com.termux.shared.termux.settings.preferences.TermuxAPIAppSharedPreferences;
import com.termux.shared.termux.settings.preferences.TermuxFloatAppSharedPreferences;
import com.termux.shared.termux.settings.preferences.TermuxTaskerAppSharedPreferences;
import com.termux.shared.termux.settings.preferences.TermuxWidgetAppSharedPreferences;
import com.termux.shared.android.AndroidUtils;
import com.termux.shared.termux.TermuxConstants;
import com.termux.shared.termux.TermuxUtils;
import com.termux.shared.activity.media.AppCompatActivityUtils;
import com.termux.shared.theme.NightMode;
import com.termux.app.NeoUiDesign;
import com.termux.app.NeoPreferences;
import com.termux.app.NeoDesignScheme;
import com.termux.app.NeoSurfaceFactory;
import com.termux.app.NeonPrompt;

public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        AppCompatActivityUtils.setNightMode(this, NightMode.getAppNightMode().getName(), true);

        setContentView(R.layout.activity_settings);
        if (savedInstanceState == null) {
            getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.settings, new RootPreferencesFragment())
                .commit();
        }

        AppCompatActivityUtils.setToolbar(this, com.termux.shared.R.id.toolbar);
        AppCompatActivityUtils.setShowBackButtonInActionBar(this, true);
        applyNeoChrome();
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyNeoChrome();
    }

    private void applyNeoChrome() {
        NeoDesignScheme scheme = NeoDesignScheme.fromResources(this, NeoUiDesign.current(this));
        getWindow().setStatusBarColor(scheme.background);
        getWindow().setNavigationBarColor(scheme.background);
        getWindow().getDecorView().setBackgroundColor(scheme.background);
        android.view.View toolbar = findViewById(com.termux.shared.R.id.toolbar);
        if (toolbar != null) toolbar.setBackground(NeoSurfaceFactory.panel(this, scheme));
        if (toolbar instanceof androidx.appcompat.widget.Toolbar) {
            ((androidx.appcompat.widget.Toolbar) toolbar).setTitleTextColor(scheme.text);
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }

    public static class RootPreferencesFragment extends PreferenceFragmentCompat {
        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            Context context = getContext();
            if (context == null) return;

            setPreferencesFromResource(R.xml.root_preferences, rootKey);

            bindNeoPreference("neo_glow_enabled", value -> NeoPreferences.setGlowEnabled(requireContext(), value));
            bindNeoPreference("neo_scanlines_enabled", value -> NeoPreferences.setScanlinesEnabled(requireContext(), value));
            bindNeoPreference("neo_hud_enabled", value -> NeoPreferences.setHudEnabled(requireContext(), value));
            bindNeoPreference("neo_tabs_enabled", value -> NeoPreferences.setTabsEnabled(requireContext(), value));
            bindNeoPreference("neo_reduce_motion", value -> NeoPreferences.setReduceMotion(requireContext(), value));
            bindNeoPreference("neo_palette_history_enabled", value -> NeoPreferences.setPaletteHistoryEnabled(requireContext(), value));

            Preference welcomeBanner = findPreference("neo_welcome_banner_style");
            if (welcomeBanner != null) {
                updateWelcomeBannerSummary(welcomeBanner);
                welcomeBanner.setOnPreferenceClickListener(preference -> {
                    showWelcomeBannerPicker(preference);
                    return true;
                });
            }

            Preference design = findPreference("neo_ui_design");
            if (design != null) {
                updateDesignSummary(design);
                design.setOnPreferenceClickListener(preference -> {
                    showDesignPicker(design);
                    return true;
                });
            }
            updateEffectAvailability();

            Preference reset = findPreference("neo_reset_appearance");
            if (reset != null) reset.setOnPreferenceClickListener(preference -> {
                new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle(R.string.neo_reset_appearance_title)
                    .setMessage(R.string.neo_reset_appearance_confirm)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                        NeoPreferences.resetAppearance(requireContext());
                        NeonPrompt.refreshInstalled(NeonPrompt.BannerStyle.NEON);
                        requireActivity().recreate();
                    }).show();
                return true;
            });

            new Thread() {
                @Override
                public void run() {
                    configureTermuxAPIPreference(context);
                    configureTermuxFloatPreference(context);
                    configureTermuxTaskerPreference(context);
                    configureTermuxWidgetPreference(context);
                    configureAboutPreference(context);
                    configureDonatePreference(context);
                }
            }.start();
        }

        private void bindNeoPreference(String key, java.util.function.Consumer<Boolean> setter) {
            Preference preference = findPreference(key);
            if (preference instanceof androidx.preference.SwitchPreferenceCompat) {
                ((androidx.preference.SwitchPreferenceCompat) preference).setOnPreferenceChangeListener((item, value) -> {
                    setter.accept((Boolean) value);
                    return true;
                });
            }
        }

        private void updateDesignSummary(Preference preference) {
            preference.setSummary(NeoUiDesign.current(requireContext()).label);
        }

        private void updateWelcomeBannerSummary(Preference preference) {
            preference.setSummary(NeoPreferences.welcomeBannerStyle(requireContext()).label);
        }

        private void showWelcomeBannerPicker(Preference preference) {
            Context context = requireContext();
            NeonPrompt.BannerStyle[] styles = NeonPrompt.BannerStyle.values();
            String[] labels = new String[styles.length];
            for (int i = 0; i < styles.length; i++) labels[i] = styles[i].label;
            new androidx.appcompat.app.AlertDialog.Builder(context)
                .setTitle(R.string.neo_welcome_banner_dialog_title)
                .setItems(labels, (dialog, which) -> {
                    NeonPrompt.BannerStyle selected = styles[which];
                    NeoPreferences.setWelcomeBannerStyle(context, selected);
                    NeonPrompt.refreshInstalled(selected);
                    updateWelcomeBannerSummary(preference);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
        }

        private void updateEffectAvailability() {
            NeoUiDesign design = NeoUiDesign.current(requireContext());
            Preference glow = findPreference("neo_glow_enabled");
            Preference scanlines = findPreference("neo_scanlines_enabled");
            if (glow != null) glow.setEnabled(design.supportsGlow);
            if (scanlines != null) scanlines.setEnabled(design.supportsScanlines);
        }

        private void showDesignPicker(Preference preference) {
            Context context = requireContext();
            NeoUiDesign selected = NeoUiDesign.current(context);
            android.widget.LinearLayout list = new android.widget.LinearLayout(context);
            list.setOrientation(android.widget.LinearLayout.VERTICAL);
            int pad = Math.round(18 * getResources().getDisplayMetrics().density);
            list.setPadding(pad, 0, pad, 0);

            for (NeoUiDesign design : NeoUiDesign.values()) {
                android.widget.LinearLayout row = new android.widget.LinearLayout(context);
                row.setGravity(android.view.Gravity.CENTER_VERTICAL);
                row.setPadding(0, pad / 2, 0, pad / 2);
                row.setMinimumHeight(Math.round(64 * getResources().getDisplayMetrics().density));

                NeoDesignScheme previewScheme = NeoDesignScheme.fromResources(context, design);
                row.setBackground(NeoSurfaceFactory.interactive(context, previewScheme, design == selected));

                android.view.View swatch = new android.view.View(context);
                android.graphics.drawable.GradientDrawable preview = new android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.TL_BR, previewColors(design));
                preview.setCornerRadius(14 * getResources().getDisplayMetrics().density);
                preview.setStroke(Math.max(1, Math.round(getResources().getDisplayMetrics().density)), 0x88999999);
                swatch.setBackground(preview);
                row.addView(swatch, new android.widget.LinearLayout.LayoutParams(
                    Math.round(54 * getResources().getDisplayMetrics().density),
                    Math.round(42 * getResources().getDisplayMetrics().density)));

                android.widget.LinearLayout text = new android.widget.LinearLayout(context);
                text.setOrientation(android.widget.LinearLayout.VERTICAL);
                text.setPadding(pad, 0, 0, 0);
                android.widget.TextView title = new android.widget.TextView(context);
                title.setText(design.label + (design == selected ? "  ✓" : ""));
                title.setTextSize(16);
                title.setTextColor(previewScheme.text);
                title.setTypeface(design.monospace ? android.graphics.Typeface.MONOSPACE : android.graphics.Typeface.DEFAULT,
                    android.graphics.Typeface.BOLD);
                android.widget.TextView description = new android.widget.TextView(context);
                description.setText(design.description);
                description.setTextSize(12);
                description.setTextColor(previewScheme.mutedText);
                text.addView(title);
                text.addView(description);
                row.addView(text, new android.widget.LinearLayout.LayoutParams(0,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                row.setOnClickListener(v -> {
                    NeoUiDesign.set(context, design);
                    updateDesignSummary(preference);
                    updateEffectAvailability();
                    ((SettingsActivity) requireActivity()).applyNeoChrome();
                    android.widget.Toast.makeText(context, R.string.neo_ui_design_changed,
                        android.widget.Toast.LENGTH_SHORT).show();
                    ((android.content.DialogInterface) v.getTag()).dismiss();
                });
                list.addView(row);
            }

            android.widget.ScrollView scroll = new android.widget.ScrollView(context);
            scroll.addView(list);
            androidx.appcompat.app.AlertDialog dialog = new androidx.appcompat.app.AlertDialog.Builder(context)
                .setTitle(R.string.neo_ui_design_dialog_title)
                .setView(scroll)
                .setNegativeButton(android.R.string.cancel, null)
                .create();
            for (int i = 0; i < list.getChildCount(); i++) list.getChildAt(i).setTag(dialog);
            dialog.show();
        }

        private int[] previewColors(NeoUiDesign design) {
            NeoDesignScheme scheme = NeoDesignScheme.fromResources(requireContext(), design);
            return new int[]{scheme.background, scheme.surface, scheme.accent};
        }

        private void configureTermuxAPIPreference(@NonNull Context context) {
            Preference termuxAPIPreference = findPreference("termux_api");
            if (termuxAPIPreference != null) {
                TermuxAPIAppSharedPreferences preferences = TermuxAPIAppSharedPreferences.build(context, false);
                // If failed to get app preferences, then likely app is not installed, so do not show its preference
                termuxAPIPreference.setVisible(preferences != null);
            }
        }

        private void configureTermuxFloatPreference(@NonNull Context context) {
            Preference termuxFloatPreference = findPreference("termux_float");
            if (termuxFloatPreference != null) {
                TermuxFloatAppSharedPreferences preferences = TermuxFloatAppSharedPreferences.build(context, false);
                // If failed to get app preferences, then likely app is not installed, so do not show its preference
                termuxFloatPreference.setVisible(preferences != null);
            }
        }

        private void configureTermuxTaskerPreference(@NonNull Context context) {
            Preference termuxTaskerPreference = findPreference("termux_tasker");
            if (termuxTaskerPreference != null) {
                TermuxTaskerAppSharedPreferences preferences = TermuxTaskerAppSharedPreferences.build(context, false);
                // If failed to get app preferences, then likely app is not installed, so do not show its preference
                termuxTaskerPreference.setVisible(preferences != null);
            }
        }

        private void configureTermuxWidgetPreference(@NonNull Context context) {
            Preference termuxWidgetPreference = findPreference("termux_widget");
            if (termuxWidgetPreference != null) {
                TermuxWidgetAppSharedPreferences preferences = TermuxWidgetAppSharedPreferences.build(context, false);
                // If failed to get app preferences, then likely app is not installed, so do not show its preference
                termuxWidgetPreference.setVisible(preferences != null);
            }
        }

        private void configureAboutPreference(@NonNull Context context) {
            Preference aboutPreference = findPreference("about");
            if (aboutPreference != null) {
                aboutPreference.setOnPreferenceClickListener(preference -> {
                    new Thread() {
                        @Override
                        public void run() {
                            String title = "About";

                            StringBuilder aboutString = new StringBuilder();
                            aboutString.append(TermuxUtils.getAppInfoMarkdownString(context, TermuxUtils.AppInfoMode.TERMUX_AND_PLUGIN_PACKAGES));
                            aboutString.append("\n\n").append(AndroidUtils.getDeviceInfoMarkdownString(context, true));
                            aboutString.append("\n\n").append(TermuxUtils.getImportantLinksMarkdownString(context));

                            String userActionName = UserAction.ABOUT.getName();

                            ReportInfo reportInfo = new ReportInfo(userActionName,
                                TermuxConstants.TERMUX_APP.TERMUX_SETTINGS_ACTIVITY_NAME, title);
                            reportInfo.setReportString(aboutString.toString());
                            reportInfo.setReportSaveFileLabelAndPath(userActionName,
                                Environment.getExternalStorageDirectory() + "/" +
                                    FileUtils.sanitizeFileName(TermuxConstants.TERMUX_APP_NAME + "-" + userActionName + ".log", true, true));

                            ReportActivity.startReportActivity(context, reportInfo);
                        }
                    }.start();

                    return true;
                });
            }
        }

        private void configureDonatePreference(@NonNull Context context) {
            Preference donatePreference = findPreference("donate");
            if (donatePreference != null) {
                String signingCertificateSHA256Digest = PackageUtils.getSigningCertificateSHA256DigestForPackage(context);
                if (signingCertificateSHA256Digest != null) {
                    // If APK is a Google Playstore release, then do not show the donation link
                    // since Termux isn't exempted from the playstore policy donation links restriction
                    // Check Fund solicitations: https://pay.google.com/intl/en_in/about/policy/
                    String apkRelease = TermuxUtils.getAPKRelease(signingCertificateSHA256Digest);
                    if (apkRelease == null || apkRelease.equals(TermuxConstants.APK_RELEASE_GOOGLE_PLAYSTORE_SIGNING_CERTIFICATE_SHA256_DIGEST)) {
                        donatePreference.setVisible(false);
                        return;
                    } else {
                        donatePreference.setVisible(true);
                    }
                }

                donatePreference.setOnPreferenceClickListener(preference -> {
                    ShareUtils.openUrl(context, TermuxConstants.TERMUX_DONATE_URL);
                    return true;
                });
            }
        }
    }

}
