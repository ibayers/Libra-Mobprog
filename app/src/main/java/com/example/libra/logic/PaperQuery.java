package com.example.libra.logic;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Parameter /works OpenAlex. Nilai kosong dilewati; filter digabung dengan koma (AND). */
public final class PaperQuery {
    private static final String SELECT = "id,doi,title,display_name,publication_year,type,authorships,"
            + "primary_location,open_access,biblio,cited_by_count,abstract_inverted_index";

    private PaperQuery() {}

    /** @param topicFilter filter siap pakai dari Categories.ACADEMIC_FILTERS, mis. "primary_topic.field.id:17". */
    public static Map<String, String> build(String q, String author, int yearFrom, int yearTo, String doi,
                                            boolean oaOnly, String topicFilter, int page) {
        List<String> filters = new ArrayList<>();
        if (notBlank(q)) filters.add("title_and_abstract.search:" + q.trim().replace(',', ' '));
        if (notBlank(author)) filters.add("raw_author_name.search:\"" + author.trim().replace('"', ' ') + "\"");
        if (yearFrom > 0) filters.add("from_publication_date:" + yearFrom + "-01-01");
        if (yearTo > 0) filters.add("to_publication_date:" + yearTo + "-12-31");
        if (notBlank(doi)) filters.add("doi:" + PaperMapper.doiPlain(doi));
        if (oaOnly) filters.add("is_oa:true");
        if (notBlank(topicFilter)) filters.add(topicFilter);

        Map<String, String> p = new LinkedHashMap<>();
        if (!filters.isEmpty()) p.put("filter", String.join(",", filters));
        p.put("per-page", "20");
        p.put("page", String.valueOf(Math.max(1, page)));
        p.put("select", SELECT);
        return p;
    }

    /** Daftar awal tab Academic Works: artikel open access tahun ini, paling banyak dikutip. */
    public static Map<String, String> trending(int year, int page) {
        Map<String, String> p = build("", "", 0, 0, "", true, "from_publication_date:" + year + "-01-01", page);
        p.put("sort", "cited_by_count:desc");
        return p;
    }

    private static boolean notBlank(String s) { return s != null && !s.trim().isEmpty(); }
}
