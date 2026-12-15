package com.example.libra.logic;

import com.example.libra.data.model.Reference;

/** Bentuk kutipan dari reference. Dipakai tombol Copy citation dan ekspor bibliografi. */
public final class Citation {
    private Citation() {}

    /** "Vaswani, A., Shazeer, N. (2017). Attention Is All You Need. NeurIPS. https://doi.org/…" */
    public static String apa(Reference r) {
        StringBuilder text = new StringBuilder();
        if (!r.authors.isEmpty()) {
            text.append(r.authorText()).append(" (")
                    .append(r.year == null ? "n.d." : r.year).append(").");
        }
        text.append(" ").append(r.title).append(".");
        if (!r.publisher.isEmpty()) {
            text.append(" ").append(r.publisher).append(".");
        }
        if (!r.doi.isEmpty()) {
            text.append(" https://doi.org/").append(r.doi);
        }
        return text.toString().trim();
    }
}
