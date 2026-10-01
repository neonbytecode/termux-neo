package com.termux.app;

import android.content.Context;

import androidx.core.content.ContextCompat;

import com.termux.R;

/** Fully resolved semantic colors and metrics for one Neo UI design. */
public final class NeoDesignScheme {
    public final NeoUiDesign design;
    public final int background;
    public final int surface;
    public final int raised;
    public final int text;
    public final int mutedText;
    public final int accent;
    public final int accent2;
    public final int error;
    public final int border;
    public final int selection;

    private NeoDesignScheme(NeoUiDesign design, int background, int surface, int raised, int text,
                            int mutedText, int accent, int accent2, int error, int border, int selection) {
        this.design = design;
        this.background = opaque(background);
        this.surface = surface;
        this.raised = raised;
        this.text = opaque(text);
        this.mutedText = opaque(mutedText);
        this.accent = opaque(accent);
        this.accent2 = opaque(accent2);
        this.error = opaque(error);
        this.border = border;
        this.selection = selection;
    }

    public static NeoDesignScheme resolve(NeoUiDesign design, int background, int text,
                                          int accent, int accent2, int error) {
        return resolve(design, background, text, accent, accent2, error, luminance(background) > 0.42);
    }

    public static NeoDesignScheme resolve(NeoUiDesign design, int background, int text,
                                          int accent, int accent2, int error, boolean light) {
        switch (design) {
            case MORPHISM_GLASS: {
                background = light ? 0xffeef1f8 : 0xff101522;
                text = light ? 0xff1d2433 : 0xffeef2ff;
                accent = light ? 0xff3458a5 : 0xff9ec5ff;
                accent2 = light ? 0xff67489b : 0xffd9b8ff;
                int glass = light ? blend(background, 0xffffffff, 0.56f) : blend(background, 0xff7785aa, 0.22f);
                int raised = light ? blend(glass, 0xffffffff, 0.42f) : blend(glass, 0xffffffff, 0.12f);
                int glassAccent = light ? blend(accent, 0xff3458a5, 0.38f) : blend(accent, 0xffa8c7ff, 0.48f);
                return new NeoDesignScheme(design, background, alpha(glass, 0xe8), alpha(raised, 0xf2),
                    text, blend(text, background, 0.36f), glassAccent, blend(accent2, 0xffd9b8ff, 0.38f), error,
                    alpha(light ? 0xffffffff : glassAccent, 0x82), alpha(glassAccent, 0x35));
            }
            case AURORA_STUDIO: {
                background = light ? 0xfff6f3ff : 0xff0d1530;
                text = light ? 0xff25213a : 0xfff1efff;
                int auroraSurface = light ? blend(background, 0xffdcd7ff, 0.44f) : blend(background, 0xff49358a, 0.34f);
                int auroraRaised = light ? blend(background, 0xffc9fff4, 0.45f) : blend(background, 0xff166b70, 0.34f);
                int auroraAccent = light ? 0xff176d68 : 0xff8de8d2;
                int auroraAccent2 = light ? 0xff6848b8 : 0xffb9a2ff;
                return new NeoDesignScheme(design, background, opaque(auroraSurface), opaque(auroraRaised),
                    text, blend(text, background, 0.38f), auroraAccent, auroraAccent2, error,
                    alpha(auroraAccent2, 0xa0), alpha(auroraAccent, 0x34));
            }
            case MONO_TERMINAL: {
                int monoBg = light ? 0xfffafaf7 : 0xff080a08;
                int monoSurface = light ? 0xffeeeeea : 0xff111411;
                int monoRaised = light ? 0xffe3e3de : 0xff1c211c;
                int monoText = light ? 0xff181a18 : 0xffecefe8;
                int monoAccent = light ? 0xff365314 : 0xffb8ff66;
                return new NeoDesignScheme(design, monoBg, monoSurface, monoRaised, monoText,
                    light ? 0xff5d625b : 0xffa8afa3, monoAccent, monoText, light ? 0xffa32020 : 0xffff7d7d,
                    alpha(monoAccent, 0xa8), alpha(monoAccent, 0x28));
            }
            case SOLARIZED_FOCUS: {
                int solarBg = light ? 0xfffdf6e3 : 0xff002b36;
                int solarSurface = light ? 0xffeee8d5 : 0xff073642;
                int solarRaised = light ? 0xffe5dec9 : 0xff10434e;
                int solarText = light ? 0xff4c6269 : 0xffc4d1d1;
                return new NeoDesignScheme(design, solarBg, solarSurface, solarRaised, solarText,
                    light ? 0xff657b83 : 0xff93a1a1, 0xff268bd2, 0xff2aa198, 0xffdc322f,
                    alpha(0xff268bd2, 0x90), alpha(0xff2aa198, 0x2c));
            }
            case HIGH_CONTRAST: {
                int highBg = light ? 0xffffffff : 0xff000000;
                int highSurface = light ? 0xfff2f2f2 : 0xff0b0b0b;
                int highText = light ? 0xff000000 : 0xffffffff;
                int highAccent = light ? 0xff0037a6 : 0xffffff00;
                return new NeoDesignScheme(design, highBg, highSurface, light ? 0xffe4e4e4 : 0xff191919,
                    highText, light ? 0xff303030 : 0xffdedede, highAccent,
                    light ? 0xff5b21b6 : 0xff00ffff, light ? 0xffa00000 : 0xffff6b6b,
                    highText, alpha(highAccent, 0x40));
            }
            case NEO:
            default:
                // The Cyberpunk Neon design is intentionally a fixed dark control-room palette;
                // other selectable designs remain available for users who prefer light surfaces.
                int neoBg = 0xff07090d;
                int neoText = 0xfff2f4f7;
                int neoAccent = 0xfffcee0a;
                int neoAccent2 = 0xff00eaff;
                int neoSurface = 0xff0d1118;
                int neoRaised = 0xff151b24;
                return new NeoDesignScheme(design, neoBg, neoSurface, neoRaised, neoText,
                    0xffaab4c0, neoAccent, neoAccent2, 0xffff4268,
                    alpha(neoAccent, 0xc0), alpha(neoAccent, 0x30));
        }
    }

    public static NeoDesignScheme fromResources(Context context, NeoUiDesign design) {
        boolean light = (context.getResources().getConfiguration().uiMode
            & android.content.res.Configuration.UI_MODE_NIGHT_MASK) != android.content.res.Configuration.UI_MODE_NIGHT_YES;
        return resolve(design, ContextCompat.getColor(context, R.color.neo_bg),
            ContextCompat.getColor(context, R.color.neo_text), ContextCompat.getColor(context, R.color.neo_accent),
            ContextCompat.getColor(context, R.color.neo_accent2), ContextCompat.getColor(context, R.color.neo_error), light);
    }

    static int blend(int first, int second, float amount) {
        float inverse = 1f - amount;
        int r = Math.round(((first >> 16) & 0xff) * inverse + ((second >> 16) & 0xff) * amount);
        int g = Math.round(((first >> 8) & 0xff) * inverse + ((second >> 8) & 0xff) * amount);
        int b = Math.round((first & 0xff) * inverse + (second & 0xff) * amount);
        return 0xff000000 | r << 16 | g << 8 | b;
    }

    static int alpha(int color, int alpha) { return (color & 0x00ffffff) | alpha << 24; }
    private static int opaque(int color) { return color | 0xff000000; }

    static double contrast(int first, int second) {
        double a = luminance(first), b = luminance(second);
        return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
    }

    private static double luminance(int color) {
        return channel((color >> 16) & 0xff) * 0.2126
            + channel((color >> 8) & 0xff) * 0.7152 + channel(color & 0xff) * 0.0722;
    }

    private static double channel(int value) {
        double normalized = value / 255.0;
        return normalized <= 0.03928 ? normalized / 12.92 : Math.pow((normalized + 0.055) / 1.055, 2.4);
    }
}
