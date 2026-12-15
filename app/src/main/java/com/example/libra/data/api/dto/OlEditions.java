package com.example.libra.data.api.dto;

import java.util.List;

/** Daftar edisi dari works/{id}/editions.json. Setiap entri membawa title dan description seperti OlWork. */
public class OlEditions {
    public List<OlWork> entries;
}
