package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.termux.R;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

/**
 * The touch-target floor is declared twice: as a dimen for the controls that live in
 * activity_termux.xml, and as a constant for the ones built in code. Nothing makes them agree, so
 * a change to one would silently leave the other too small.
 */
@RunWith(RobolectricTestRunner.class)
public class NeoTouchTargetTest {

    @Test
    public void theXmlDimenMatchesTheCodeConstant() {
        android.content.res.Resources resources =
            RuntimeEnvironment.getApplication().getResources();
        float fromXml = resources.getDimension(R.dimen.neo_min_touch_target)
            / resources.getDisplayMetrics().density;
        assertEquals(NeoTokens.MIN_TOUCH_TARGET_DP, fromXml, 0.01f);
    }

    @Test
    public void theTargetMeetsAndroidsRecommendedMinimum() {
        // 48dp is the documented accessibility floor. Dropping below it is the regression to catch.
        assertTrue("touch target must stay at 48dp", NeoTokens.MIN_TOUCH_TARGET_DP >= 48f);
    }
}
