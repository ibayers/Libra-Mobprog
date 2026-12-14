package com.example.libra.data.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Profil user: nama, email, dan minat baca. */
public class UserProfile implements Serializable {
    public String name = "";
    public String email = "";
    public List<String> interests = new ArrayList<>();

    /** Nama depan untuk inisial avatar; kosong bila nama kosong. */
    public String firstName() {
        String trimmed = name.trim();
        int space = trimmed.indexOf(' ');
        return space < 0 ? trimmed : trimmed.substring(0, space);
    }
}
