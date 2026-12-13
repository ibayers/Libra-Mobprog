package com.example.libra.logic;

import com.example.libra.data.model.ReadingSession;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/** Statistik membaca dari daftar sesi. */
public final class ReadingStats {
    private ReadingStats() {}

    /** Hari berturut-turut yang punya sesi, berakhir hari ini atau kemarin. 0 bila tidak ada. */
    public static int streak(Collection<String> sessionDates, LocalDate today) {
        Set<String> days = new HashSet<>(sessionDates);
        LocalDate cursor = days.contains(today.toString()) ? today : today.minusDays(1);
        int count = 0;
        while (days.contains(cursor.toString())) {
            count++;
            cursor = cursor.minusDays(1);
        }
        return count;
    }

    public static int minutesSince(Collection<ReadingSession> sessions, LocalDate from) {
        String limit = from.toString();
        int sum = 0;
        for (ReadingSession s : sessions) {
            if (s.date != null && s.date.compareTo(limit) >= 0) {
                sum += s.minutes;
            }
        }
        return sum;
    }

    /** "45m" di bawah satu jam; selain itu dibulatkan ke jam: "12 hrs". */
    public static String hoursText(int minutes) {
        return minutes < 60 ? minutes + "m" : Math.round(minutes / 60.0) + " hrs";
    }

    /** Laju baca: halaman per menit dari sesi yang mencatat halaman. 0 bila belum ada. */
    public static double pagesPerMinute(Collection<ReadingSession> sessions) {
        int pages = 0;
        int minutes = 0;
        for (ReadingSession s : sessions) {
            if (s.pagesRead > 0 && s.minutes > 0) {
                pages += s.pagesRead;
                minutes += s.minutes;
            }
        }
        return minutes == 0 ? 0 : pages / (double) minutes;
    }

    /** "4h 15m", "40m", atau "" bila laju belum diketahui. Dibulatkan ke menit terdekat. */
    public static String timeLeftText(int pagesLeft, double pagesPerMinute) {
        if (pagesPerMinute <= 0) {
            return "";
        }
        int minutes = (int) Math.round(pagesLeft / pagesPerMinute);
        int hours = minutes / 60;
        return hours > 0 ? hours + "h " + minutes % 60 + "m" : minutes + "m";
    }
}
