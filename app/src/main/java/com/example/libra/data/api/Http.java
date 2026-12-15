package com.example.libra.data.api;

import com.example.libra.data.Callback;
import java.io.IOException;
import retrofit2.Response;

/** Satu jalur untuk semua panggilan Retrofit: respons sukses → Callback, selain itu → Exception. */
public final class Http {
    private Http() {}

    public static <T> void call(retrofit2.Call<T> call, final Callback<T> callback) {
        call.enqueue(new retrofit2.Callback<T>() {
            @Override public void onResponse(retrofit2.Call<T> c, Response<T> response) {
                if (response.isSuccessful() && response.body() != null) callback.onResult(response.body(), null);
                else callback.onResult(null, new ApiException(response.code()));
            }

            @Override public void onFailure(retrofit2.Call<T> c, Throwable t) {
                callback.onResult(null, t instanceof Exception ? (Exception) t : new IOException(t));
            }
        });
    }
}
