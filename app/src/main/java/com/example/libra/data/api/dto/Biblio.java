package com.example.libra.data.api.dto;

import com.google.gson.annotations.SerializedName;

public class Biblio {
    public String volume;
    public String issue;
    @SerializedName("first_page") public String firstPage;
    @SerializedName("last_page") public String lastPage;
}
