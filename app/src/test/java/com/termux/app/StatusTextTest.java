package com.termux.app;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class StatusTextTest {

    @Test
    public void formatsTimeAndBattery() {
        assertEquals("09:05  ▮87%", StatusText.format(9, 5, 87, false));
        assertEquals("23:59  ⚡100%", StatusText.format(23, 59, 100, true));
    }

    @Test
    public void omitsBatteryWhenUnknown() {
        assertEquals("00:00", StatusText.format(0, 0, -1, false));
    }

    @Test
    public void clampsPercentAbove100() {
        assertEquals("12:00  ▮100%", StatusText.format(12, 0, 130, false));
    }

    @Test
    public void percentFromLevelAndScale() {
        assertEquals(50, StatusText.percent(50, 100));
        assertEquals(33, StatusText.percent(1, 3));
        assertEquals(-1, StatusText.percent(-1, 100));
        assertEquals(-1, StatusText.percent(50, 0));
    }
}
