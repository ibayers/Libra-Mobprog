package com.example.libra.data.api;

import com.example.libra.data.api.dto.OlEditions;
import com.example.libra.data.api.dto.OlSearch;
import com.example.libra.data.api.dto.OlWork;
import java.util.Map;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.QueryMap;

public interface OpenLibraryApi {
    @GET("search.json")
    Call<OlSearch> search(@QueryMap Map<String, String> params);

    /** GET works/OL17618370W.json — dua segmen agar "/" tidak di-encode. */
    @GET("{type}/{id}.json")
    Call<OlWork> work(@Path("type") String type, @Path("id") String id);

    /** GET works/OL17618370W/editions.json — deskripsi sering hanya tersimpan di edisi. */
    @GET("works/{id}/editions.json")
    Call<OlEditions> editions(@Path("id") String id, @Query("limit") int limit);
}
