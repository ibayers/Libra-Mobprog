package com.example.libra.logic;

import static org.junit.Assert.assertEquals;

import com.example.libra.data.model.ReadingSession;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

public class ReadingStatsTest {
    @Test
    public void streakCountsConsecutiveDaysEndingTodayOrYesterday() {
        List<String> dates = Arrays.asList("2026-12-12", "2026-12-11", "2026-12-10", "2026-12-08");
        assertEquals(3, ReadingStats.streak(dates, LocalDate.of(2026, 12, 12)));
        assertEquals(3, ReadingStats.streak(dates, LocalDate.of(2026, 12, 13)));
        assertEquals(0, ReadingStats.streak(dates, LocalDate.of(2026, 12, 14)));
    }

    @Test
    public void duplicateDatesDoNotInflateStreak() {
        assertEquals(1, ReadingStats.streak(Arrays.asList("2026-12-12", "2026-12-12"), LocalDate.of(2026, 12, 12)));
    }

    @Test
    public void minutesAreSummedFromTheGivenDate() {
        List<ReadingSession> sessions = Arrays.asList(session("2026-12-01", 30, 0), session("2026-12-10", 45, 0), session("2026-11-30", 99, 0));
        assertEquals(75, ReadingStats.minutesSince(sessions, LocalDate.of(2026, 12, 1)));
    }

    @Test
    public void hoursTextUsesMinutesBelowOneHour() {
        assertEquals("45m", ReadingStats.hoursText(45));
        assertEquals("12 hrs", ReadingStats.hoursText(715));
    }

    @Test
    public void readingSpeedUsesOnlySessionsThatRecordedPages() {
        List<ReadingSession> sessions = Arrays.asList(session("2026-12-10", 60, 81), session("2026-12-11", 30, 40), session("2026-12-12", 45, 0));
        assertEquals(121.0 / 90, ReadingStats.pagesPerMinute(sessions), 1e-9);
        assertEquals(0.0, ReadingStats.pagesPerMinute(Arrays.asList(session("2026-12-12", 45, 0))), 1e-9);
    }

    @Test
    public void timeLeftRoundsToMinutesAndOmitsHoursWhenShort() {
        assertEquals("4h 15m", ReadingStats.timeLeftText(344, 344 / 255.0));
        assertEquals("41m", ReadingStats.timeLeftText(55, 81 / 60.0));
        assertEquals("", ReadingStats.timeLeftText(344, 0));
    }

    private static ReadingSession session(String date, int minutes, int pages) {
        ReadingSession s = new ReadingSession();
        s.date = date;
        s.minutes = minutes;
        s.pagesRead = pages;
        return s;
    }
}
