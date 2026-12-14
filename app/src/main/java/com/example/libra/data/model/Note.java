package com.example.libra.data.model;

import java.io.Serializable;

/** Catatan di dalam sebuah project; boleh terkait sebuah reference atau buku di rak. */
public class Note implements Serializable {
    public static final String SOURCE_BOOK = "BOOK";
    public static final String SOURCE_REFERENCE = "REFERENCE";

    public String id;
    public String title = "";
    /** Isi catatan dalam HTML (lihat NoteFormatter). */
    public String bodyHtml = "";
    public String projectId;
    /** SOURCE_BOOK, SOURCE_REFERENCE, atau null. */
    public String sourceKind;
    /** ID reference atau kunci buku di rak. */
    public String sourceId;
    public String sourcePage;
    public long createdAt;
    public long updatedAt;
}
