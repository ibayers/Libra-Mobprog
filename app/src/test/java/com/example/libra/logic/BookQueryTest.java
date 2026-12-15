package com.example.libra.logic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import org.junit.Test;

public class BookQueryTest {
    @Test public void emptyFiltersAreOmittedAndPageStartsAtOne() {
        Map<String, String> p = BookQuery.build("", null, "  ", null, "", 0);

        assertEquals("20", p.get("limit"));
        assertEquals("1", p.get("page"));
        assertFalse(p.containsKey("q"));
        assertFalse(p.containsKey("author"));
        assertTrue(p.containsKey("fields"));
    }

    @Test public void filledFiltersAreTrimmed() {
        Map<String, String> p = BookQuery.build(" clean code ", "technology", "martin", "eng", "9780132350884", 3);

        assertEquals("clean code", p.get("q"));
        assertEquals("technology", p.get("subject"));
        assertEquals("martin", p.get("author"));
        assertEquals("eng", p.get("language"));
        assertEquals("9780132350884", p.get("isbn"));
        assertEquals("3", p.get("page"));
    }

    @Test public void trendingSubjectFollowsCatalogOrderAndFallsBackToScience() {
        assertEquals("world history", BookQuery.trendingSubject(Arrays.asList("Personal Development", "History")));
        assertEquals("science", BookQuery.trendingSubject(Collections.<String>emptyList()));
        assertEquals("science", BookQuery.trendingSubject(Arrays.asList("Cooking")));
    }
}
