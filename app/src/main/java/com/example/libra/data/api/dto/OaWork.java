package com.example.libra.data.api.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import java.util.Map;

public class OaWork {
    public String id;
    public String doi;
    public String title;
    @SerializedName("display_name") public String displayName;
    @SerializedName("publication_year") public Integer publicationYear;
    public String type;
    public List<Authorship> authorships;
    @SerializedName("primary_location") public PrimaryLocation primaryLocation;
    @SerializedName("open_access") public OpenAccess openAccess;
    public Biblio biblio;
    @SerializedName("cited_by_count") public Long citedBy;
    @SerializedName("abstract_inverted_index") public Map<String, List<Integer>> abstractInvertedIndex;
}
