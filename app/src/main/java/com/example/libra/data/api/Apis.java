package com.example.libra.data.api;

import android.os.SystemClock;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/** Instance Retrofit dibuat sekali per sumber. */
public final class Apis {
    private static OpenLibraryApi openLibrary;
    private static OpenAlexApi openAlex;

    private Apis() {}

    public static synchronized OpenLibraryApi openLibrary() {
        if (openLibrary == null) openLibrary = build("https://openlibrary.org/", true).create(OpenLibraryApi.class);
        return openLibrary;
    }

    public static synchronized OpenAlexApi openAlex() {
        if (openAlex == null) openAlex = build("https://api.openalex.org/", false).create(OpenAlexApi.class);
        return openAlex;
    }

    /**
     * Antrean Open Library: satu permintaan berjalan dan jarak antarpermintaan >= 1 detik —
     * batas laju resmi untuk klien tanpa email kontak. Interceptor berjalan di thread OkHttp, bukan thread utama.
     */
    private static final class Throttle implements Interceptor {
        private long lastRequestAt;

        @Override public Response intercept(Chain chain) throws IOException {
            synchronized (this) {
                long wait = 1000 - (SystemClock.elapsedRealtime() - lastRequestAt);
                if (wait > 0) SystemClock.sleep(wait);
                lastRequestAt = SystemClock.elapsedRealtime();
            }
            return chain.proceed(chain.request());
        }
    }

    private static Retrofit build(String baseUrl, boolean throttled) {
        // Open Library meminta klien menyebutkan dirinya di User-Agent. Tanpa data pribadi.
        OkHttpClient.Builder client = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .addInterceptor(chain -> chain.proceed(chain.request().newBuilder()
                        .header("User-Agent", "Libra/1.0 (Android; personal reading tracker)").build()));
        if (throttled) client.addInterceptor(new Throttle());
        return new Retrofit.Builder().baseUrl(baseUrl).client(client.build())
                .addConverterFactory(GsonConverterFactory.create()).build();
    }
}
