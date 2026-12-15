package com.example.libra.data.api;

import com.example.libra.data.api.dto.OaWorks;
import java.util.Map;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.QueryMap;

public interface OpenAlexApi {
    @GET("works")
    Call<OaWorks> works(@QueryMap Map<String, String> params);
}
