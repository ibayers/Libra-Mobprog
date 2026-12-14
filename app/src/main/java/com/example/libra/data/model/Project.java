package com.example.libra.data.model;

import java.io.Serializable;

/** Project riset: kumpulan reference dan note. */
public class Project implements Serializable {
    public static final String ACTIVE = "ACTIVE";
    public static final String DONE = "DONE";

    public String id;
    public String title = "";
    public String subject = "";
    public String description = "";
    public String status = ACTIVE;
    public int refCount;
    public int noteCount;
    public long createdAt;
    public long updatedAt;
}
