package com.termux.app;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;

/** Central effect policy so accessibility and low-RAM fallbacks are consistent. */
public final class NeoEffects {
    private NeoEffects() {}

    public static boolean reduced(Context context) {
        ActivityManager manager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        return NeoPreferences.reduceMotion(context) || (manager != null && manager.isLowRamDevice());
    }

    public static boolean glow(Context context, NeoUiDesign design) {
        return design.supportsGlow && NeoPreferences.glowEnabled(context) && !reduced(context);
    }

    public static boolean scanlines(Context context, NeoUiDesign design) {
        return design.supportsScanlines && NeoPreferences.scanlinesEnabled(context) && !reduced(context);
    }

    public static boolean blur(Context context, NeoUiDesign design) {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && design.supportsBlur && !reduced(context);
    }
}
