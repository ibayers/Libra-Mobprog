package com.example.libra.logic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ProgressTest {
    @Test
    public void percentRoundsAndClamps() {
        assertEquals(26, Progress.percent(120, 464));
        assertEquals(100, Progress.percent(500, 464));
        assertEquals(0, Progress.percent(-3, 464));
    }

    @Test
    public void unknownTotalMeansZeroAndEmptyText() {
        assertEquals(0, Progress.percent(120, 0));
        assertEquals("", Progress.percentText(120, 0));
        assertFalse(Progress.isFinished(320, 0));
    }

    @Test
    public void percentTextKeepsOneDecimalWhenNotWhole() {
        assertEquals("37.5%", Progress.percentText(120, 320));
        assertEquals("25.9%", Progress.percentText(120, 464));
        assertEquals("100%", Progress.percentText(400, 320));
    }

    @Test
    public void remainingIsNeverNegative() {
        assertEquals(200, Progress.remaining(120, 320));
        assertEquals(0, Progress.remaining(330, 320));
    }

    @Test
    public void finishedOnlyWhenCurrentReachesTotal() {
        assertTrue(Progress.isFinished(320, 320));
        assertFalse(Progress.isFinished(319, 320));
    }
}
