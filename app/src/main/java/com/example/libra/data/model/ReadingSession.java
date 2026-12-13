package com.example.libra.data.model;

import java.io.Serializable;

/** Satu sesi baca. date memakai yyyy-MM-dd tanggal lokal. */
public class ReadingSession implements Serializable {
    public String id;
    public String bookKey;
    public String date;
    public int minutes;
    public int pagesRead;
    public String reflection;
    public long createdAt;
}
