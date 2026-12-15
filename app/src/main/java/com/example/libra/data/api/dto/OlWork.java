package com.example.libra.data.api.dto;

import java.util.List;

/** description berupa String atau {type, value}. Field hanya diisi bila ada di respons. */
public class OlWork {
    public String title;
    public Object description;
    /** Daftar edisi: "/languages/eng" dan sejenisnya. */
    public List<OlLanguage> languages;
}
