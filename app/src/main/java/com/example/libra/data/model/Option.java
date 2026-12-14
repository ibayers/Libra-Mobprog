package com.example.libra.data.model;

import java.io.Serializable;

/** Pilihan bertanda: label untuk tampilan, value untuk query, featured untuk pil bergaya wine. */
public class Option implements Serializable {
    public final String label;
    public final String value;
    public final boolean featured;

    public Option(String label, String value, boolean featured) {
        this.label = label;
        this.value = value;
        this.featured = featured;
    }

    public Option(String label, String value) {
        this(label, value, false);
    }
}
