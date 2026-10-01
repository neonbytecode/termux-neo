package com.termux.app;

/**
 * Geometry for the command palette's window. Pure, so the keyboard-resize arithmetic is unit
 * tested rather than only observable on a device with a soft keyboard.
 */
public final class PaletteGeometry {

    private PaletteGeometry() {}

    /**
     * Height for the palette window so that it, including its footer, stays above the keyboard.
     *
     * <p>{@code visibleBottom} is {@code View.getWindowVisibleDisplayFrame}'s {@code bottom}. That
     * rect is expressed in the coordinate space of the view's <em>own</em> window, and the dialog
     * is already positioned {@code topOffset} pixels from the top of the screen, so the top offset
     * must not be subtracted again. Doing so shrank the panel a second time and left a gap between
     * the footer and the keyboard.
     *
     * @param visibleBottom bottom of the visible display frame, in window coordinates
     * @param bottomGap     pixels to leave between the panel and the keyboard
     * @param maxHeight     the panel's unconstrained height
     * @return the height to apply, never negative
     */
    public static int fitHeight(int visibleBottom, int bottomGap, int maxHeight) {
        int fit = Math.min(maxHeight, visibleBottom - bottomGap);
        return Math.max(0, fit);
    }
}
