package com.example.libra.data.model;

import java.io.Serializable;

/** Satu baris "Recent Activity": note ditambah, reference disimpan, project diperbarui, buku selesai. */
public class ActivityEvent implements Serializable {
    public static final String NOTE_ADDED = "NOTE_ADDED";
    public static final String REFERENCE_SAVED = "REFERENCE_SAVED";
    public static final String PROJECT_CREATED = "PROJECT_CREATED";
    public static final String PROJECT_UPDATED = "PROJECT_UPDATED";
    public static final String BOOK_FINISHED = "BOOK_FINISHED";

    public String id;
    public String type;
    /** mis. "Note added to AI Research" */
    public String message;
    /** mis. "Attention mechanisms · 2 hours ago" */
    public String detail;
    public String projectId;
    public long createdAt;
}
