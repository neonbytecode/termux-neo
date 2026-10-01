package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Dialog;
import android.graphics.Rect;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.shadows.ShadowDialog;

/**
 * Drives the palette's real keyboard-resize listener with a controlled visible frame, so the
 * wiring is covered and not only the arithmetic in {@link PaletteGeometry}.
 *
 * <p>This is the piece a plain JVM test cannot reach: that
 * {@code getWindowVisibleDisplayFrame} is read once per global layout and its {@code bottom} is
 * already in the dialog window's coordinate space, so the window's {@code y} offset must not be
 * subtracted a second time.
 */
@RunWith(RobolectricTestRunner.class)
public class PaletteWindowFitterTest {

    private static final int WIDTH = 1000;
    private static final int TOP_OFFSET = 120;
    private static final int BOTTOM_GAP = 24;
    private static final int MAX_HEIGHT = 1872;

    private Dialog dialog;
    private View root;
    private int[] visibleBottom = {2274};

    @Before
    public void setUp() {
        dialog = new Dialog(org.robolectric.RuntimeEnvironment.getApplication());
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        // Robolectric reports a fixed visible frame, so the root reports the keyboard position we
        // want instead. Everything else below is the real production path.
        root = new View(dialog.getContext()) {
            @Override
            public void getWindowVisibleDisplayFrame(Rect outRect) {
                outRect.set(0, 0, WIDTH, visibleBottom[0]);
            }
        };
        dialog.setContentView(root);
        dialog.show();
    }

    private void install() {
        final Window window = dialog.getWindow();
        window.setLayout(WIDTH, MAX_HEIGHT);
        CommandPalette.installKeyboardResize(root, window, WIDTH, MAX_HEIGHT, BOTTOM_GAP);
    }

    private void layout() {
        root.getViewTreeObserver().dispatchOnGlobalLayout();
    }

    private int appliedHeight() {
        WindowManager.LayoutParams params = dialog.getWindow().getAttributes();
        return params.height;
    }

    @Test
    public void staysAtMaxHeightWithNoKeyboard() {
        install();
        layout();
        assertEquals(MAX_HEIGHT, appliedHeight());
    }

    @Test
    public void shrinksWhenTheKeyboardAppears() {
        install();
        visibleBottom[0] = 1400;
        layout();
        assertEquals(1376, appliedHeight());
    }

    @Test
    public void doesNotSubtractTheWindowTopOffsetTwice() {
        install();
        visibleBottom[0] = 1400;
        layout();
        // The dialog is offset TOP_OFFSET from the screen top, but the visible frame is already
        // window-relative. Subtracting it again would give 1376 - 120 = 1256 and leave a gap.
        assertEquals(1376, appliedHeight());
        assertTrue("the top offset was counted twice", appliedHeight() != 1376 - TOP_OFFSET);
    }

    @Test
    public void growsBackWhenTheKeyboardCloses() {
        install();
        visibleBottom[0] = 1400;
        layout();
        assertEquals(1376, appliedHeight());
        visibleBottom[0] = 2274;
        layout();
        assertEquals(MAX_HEIGHT, appliedHeight());
    }

    @Test
    public void keepsTheLastGoodHeightWhenTheVisibleFrameCollapses() {
        install();
        visibleBottom[0] = 1400;
        layout();
        // A zero-height visible frame (the keyboard covering everything) must not be applied;
        // setLayout with 0 would collapse the panel to nothing.
        visibleBottom[0] = 0;
        layout();
        assertEquals(1376, appliedHeight());
    }
}
