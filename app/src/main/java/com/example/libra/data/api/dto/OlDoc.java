package com.example.libra.data.api.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/** Satu dokumen dari search.json. Semua field boleh null. */
public class OlDoc {
    public String key;
    public String title;
    @SerializedName("author_name") public List<String> authorName;
    @SerializedName("first_publish_year") public Integer firstPublishYear;
    public List<String> publisher;
    public List<String> isbn;
    @SerializedName("cover_i") public Long coverI;
    @SerializedName("number_of_pages_median") public Integer numberOfPagesMedian;
    public List<String> subject;
}
