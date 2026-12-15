package com.example.libra.logic;

import com.example.libra.data.api.dto.Authorship;
import com.example.libra.data.api.dto.OaWork;
import com.example.libra.data.model.Reference;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.TreeMap;

/** OpenAlex → Reference. Judul bisa null di OpenAlex; works tanpa judul dibuang repository. */
public final class PaperMapper {
    public static final String SOURCE = "openalex";

    private PaperMapper() {}

    public static Reference fromWork(OaWork w) {
        Reference r = new Reference();
        r.source = SOURCE;
        r.sourceId = w.id == null ? "" : w.id.substring(w.id.lastIndexOf('/') + 1);
        r.title = w.displayName != null ? w.displayName : orEmpty(w.title);
        r.authors = authorNames(w.authorships);
        r.year = w.publicationYear;
        r.publisher = w.primaryLocation == null || w.primaryLocation.source == null
                ? "" : orEmpty(w.primaryLocation.source.displayName);
        r.doi = doiPlain(w.doi);
        r.url = w.primaryLocation == null ? "" : orEmpty(w.primaryLocation.landingPageUrl);
        r.pdfUrl = w.primaryLocation == null ? "" : orEmpty(w.primaryLocation.pdfUrl);
        r.openAccess = w.openAccess != null && Boolean.TRUE.equals(w.openAccess.isOa);
        r.abstractText = abstractText(w.abstractInvertedIndex);
        r.citedBy = w.citedBy == null ? 0 : w.citedBy;
        return r;
    }

    /** OpenAlex menyimpan abstrak sebagai peta kata → posisi. Susun ulang menjadi kalimat. */
    static String abstractText(Map<String, List<Integer>> inverted) {
        if (inverted == null || inverted.isEmpty()) return "";
        TreeMap<Integer, String> ordered = new TreeMap<>();
        for (Map.Entry<String, List<Integer>> e : inverted.entrySet()) {
            if (e.getValue() == null) continue;
            for (Integer position : e.getValue()) {
                if (position != null) ordered.put(position, e.getKey());
            }
        }
        return String.join(" ", ordered.values());
    }

    /** "https://doi.org/10.48550/arXiv.1706.03762" → "10.48550/arXiv.1706.03762". */
    static String doiPlain(String doiUrl) {
        if (doiUrl == null) return "";
        return doiUrl.trim().replaceFirst("^(?i)https?://(dx\\.)?doi\\.org/", "");
    }

    /** "Vaswani, A., Shazeer, N., Parmar, N., et al." — maksimal tiga nama. */
    public static String authorsText(List<String> names) {
        if (names == null || names.isEmpty()) return "Unknown author";
        StringJoiner joiner = new StringJoiner(", ");
        for (int i = 0; i < Math.min(3, names.size()); i++) joiner.add(names.get(i));
        return names.size() > 3 ? joiner + ", et al." : joiner.toString();
    }

    private static List<String> authorNames(List<Authorship> authorships) {
        List<String> names = new ArrayList<>();
        if (authorships != null) {
            for (Authorship a : authorships) {
                if (a != null && a.author != null && a.author.displayName != null) names.add(a.author.displayName);
            }
        }
        return names;
    }

    private static String orEmpty(String s) { return s == null ? "" : s; }
}
