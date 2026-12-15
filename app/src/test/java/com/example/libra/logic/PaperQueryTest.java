package com.example.libra.logic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import java.util.Map;
import org.junit.Test;

public class PaperQueryTest {
    @Test public void emptyInputHasNoFilterAndPageStartsAtOne() {
        Map<String, String> p = PaperQuery.build("  ", null, 0, 0, "", false, "", 0);

        assertFalse(p.containsKey("filter"));
        assertEquals("20", p.get("per-page"));
        assertEquals("1", p.get("page"));
    }

    @Test public void everyFilterIsJoinedWithComma() {
        Map<String, String> p = PaperQuery.build("attention", "jasper fforde", 2015, 2020,
                "https://doi.org/10.1/abc", true, "primary_topic.field.id:17", 3);

        assertEquals("title_and_abstract.search:attention,raw_author_name.search:\"jasper fforde\","
                + "from_publication_date:2015-01-01,to_publication_date:2020-12-31,doi:10.1/abc,"
                + "is_oa:true,primary_topic.field.id:17", p.get("filter"));
        assertEquals("3", p.get("page"));
    }

    @Test public void commasInTheQueryCannotSplitFilters() {
        Map<String, String> p = PaperQuery.build("vision, transformers", "", 0, 0, "", false, "", 1);

        assertEquals("title_and_abstract.search:vision  transformers", p.get("filter"));
    }

    @Test public void trendingIsOpenAccessSortedByCitations() {
        Map<String, String> p = PaperQuery.trending(2026, 1);

        assertEquals("is_oa:true,from_publication_date:2026-01-01", p.get("filter"));
        assertEquals("cited_by_count:desc", p.get("sort"));
    }
}
