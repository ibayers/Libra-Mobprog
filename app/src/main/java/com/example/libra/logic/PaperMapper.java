package com.example.libra.logic;

public final class PaperMapper {
    public static final String SOURCE = "openalex";

    private PaperMapper() {}

    /** "https://doi.org/10.48550/arXiv.1706.03762" → "10.48550/arXiv.1706.03762". */
    static String doiPlain(String doiUrl) {
        if (doiUrl == null) return "";
        return doiUrl.trim().replaceFirst("^(?i)https?://(dx\\.)?doi\\.org/", "");
    }
}
