package com.termux.app;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.StateListDrawable;

/** Design-specific surfaces shared by tabs, palettes, drawers, rows, and controls. */
public final class NeoSurfaceFactory {
    private NeoSurfaceFactory() {}

    public static Drawable panel(Context context, NeoDesignScheme scheme) {
        return surface(context, scheme, false, false);
    }

    public static Drawable control(Context context, NeoDesignScheme scheme, boolean selected) {
        return surface(context, scheme, true, selected);
    }

    public static Drawable interactive(Context context, NeoDesignScheme scheme, boolean selected) {
        StateListDrawable states = new StateListDrawable();
        Drawable active = surface(context, scheme, true, true);
        states.addState(new int[]{android.R.attr.state_pressed}, active);
        states.addState(new int[]{android.R.attr.state_focused}, surface(context, scheme, true, true));
        states.addState(new int[]{android.R.attr.state_hovered}, surface(context, scheme, true, true));
        states.addState(new int[]{}, surface(context, scheme, true, selected));
        return states;
    }

    public static Drawable rowStates(Context context, NeoDesignScheme scheme) {
        int h = NeoTokens.dp(context.getResources(), 8), v = NeoTokens.dp(context.getResources(), 3);
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_activated},
            new InsetDrawable(control(context, scheme, true), h, v, h, v));
        states.addState(new int[]{android.R.attr.state_pressed},
            new InsetDrawable(control(context, scheme, true), h, v, h, v));
        states.addState(new int[]{android.R.attr.state_hovered},
            new InsetDrawable(control(context, scheme, true), h, v, h, v));
        states.addState(new int[]{}, new InsetDrawable(control(context, scheme, false), h, v, h, v));
        return states;
    }

    private static Drawable surface(Context context, NeoDesignScheme scheme, boolean control, boolean selected) {
        float density = context.getResources().getDisplayMetrics().density;
        int fill = selected ? scheme.selection : (control ? NeoDesignScheme.alpha(scheme.raised, 0xc8) : scheme.surface);
        int border = selected ? scheme.accent : scheme.border;
        switch (scheme.design.shape) {
            case CHAMFERED:
                float glow = selected && NeoEffects.glow(context, scheme.design)
                    ? (control ? NeoTokens.TAB_GLOW_RADIUS_DP : NeoTokens.TAB_GLOW_RADIUS_DP * 1.5f) * density : 0f;
                float scanlines = selected && NeoEffects.scanlines(context, scheme.design)
                    ? NeoTokens.TAB_SCANLINE_PERIOD_DP * density : 0f;
                float stroke = (selected ? 1.4f : 1f) * density;
                return new ChamferDrawable(fill, border, stroke,
                    (control ? NeoTokens.TAB_CHAMFER_DP : NeoTokens.PALETTE_CHAMFER_DP) * density, glow, scanlines);
            case GLASS:
                return gradient(scheme.design.cornerDp * density,
                    new int[]{NeoDesignScheme.alpha(scheme.raised, control ? 0xd8 : 0xee),
                        NeoDesignScheme.alpha(scheme.surface, control ? 0xa8 : 0xd8)}, border, density);
            case AURORA:
                return gradient(scheme.design.cornerDp * density,
                    new int[]{NeoDesignScheme.blend(fill, scheme.accent2, selected ? 0.30f : 0.16f),
                        fill, NeoDesignScheme.blend(fill, scheme.accent, selected ? 0.26f : 0.12f)}, border, density);
            case SQUARE:
                return gradient(2 * density, new int[]{fill, fill}, border, density);
            case SOFT:
            default:
                return gradient(scheme.design.cornerDp * density,
                    new int[]{NeoDesignScheme.blend(fill, scheme.raised, 0.18f), fill}, border, density);
        }
    }

    private static Drawable gradient(float radius, int[] colors, int border, float density) {
        GradientDrawable drawable = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
        drawable.setCornerRadius(radius);
        drawable.setStroke(Math.max(1, Math.round(density)), border);
        return drawable;
    }
}
