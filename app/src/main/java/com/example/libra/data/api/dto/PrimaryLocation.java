package com.example.libra.data.api.dto;

import com.google.gson.annotations.SerializedName;

public class PrimaryLocation {
    @SerializedName("landing_page_url") public String landingPageUrl;
    @SerializedName("pdf_url") public String pdfUrl;
    public Source source;
}
