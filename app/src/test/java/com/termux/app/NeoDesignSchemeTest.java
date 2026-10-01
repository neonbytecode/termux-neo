package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

public class NeoDesignSchemeTest {
    private static final int DARK_BG = 0xff08080d;
    private static final int DARK_TEXT = 0xfff2f0dc;
    private static final int LIGHT_BG = 0xfffafafc;
    private static final int LIGHT_TEXT = 0xff24233a;

    @Test public void idsAreStableAndUnique() {
        Set<String> ids = new HashSet<>();
        for (NeoUiDesign design : NeoUiDesign.values()) {
            assertTrue(design.id, ids.add(design.id));
            assertTrue(design.cornerDp >= 2);
            assertTrue(design.densityScale >= 0.8f);
        }
    }

    @Test public void everyDesignProducesReadableDarkAndLightSchemes() {
        for (NeoUiDesign design : NeoUiDesign.values()) {
            assertReadable(NeoDesignScheme.resolve(design, DARK_BG, DARK_TEXT, 0xfffcee0a, 0xff00f0ff, 0xffff3355));
            assertReadable(NeoDesignScheme.resolve(design, LIGHT_BG, LIGHT_TEXT, 0xff3458a5, 0xff6c3baa, 0xffb02030));
        }
    }

    @Test public void designsDoNotCollapseToOneVisualLanguage() {
        NeoDesignScheme neo = NeoDesignScheme.resolve(NeoUiDesign.NEO, DARK_BG, DARK_TEXT,
            0xfffcee0a, 0xff00f0ff, 0xffff3355);
        for (NeoUiDesign design : NeoUiDesign.values()) {
            if (design == NeoUiDesign.NEO) continue;
            NeoDesignScheme other = NeoDesignScheme.resolve(design, DARK_BG, DARK_TEXT,
                0xfffcee0a, 0xff00f0ff, 0xffff3355);
            assertNotEquals(design.name(), neo.surface, other.surface);
        }
        assertEquals(NeoUiDesign.Shape.GLASS, NeoUiDesign.MORPHISM_GLASS.shape);
        assertEquals(NeoUiDesign.Shape.SQUARE, NeoUiDesign.MONO_TERMINAL.shape);
    }

    private static void assertReadable(NeoDesignScheme scheme) {
        assertTrue(scheme.design + " text/surface contrast=" + NeoDesignScheme.contrast(scheme.text, scheme.surface),
            NeoDesignScheme.contrast(scheme.text, scheme.surface) >= 4.5);
        assertTrue(scheme.design + " text/background contrast=" + NeoDesignScheme.contrast(scheme.text, scheme.background),
            NeoDesignScheme.contrast(scheme.text, scheme.background) >= 4.5);
    }
}
