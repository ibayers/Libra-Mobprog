package com.example.libra.util;

import android.content.Context;
import com.example.libra.R;
import com.example.libra.data.api.ApiException;
import java.io.IOException;

/** Pesan kesalahan sumber data yang menjelaskan sebabnya. */
public final class SourceErrors {
    private SourceErrors() {}

    /** @param sourceName mis. "Open Library" atau "OpenAlex" */
    public static String message(Context context, Exception error, String sourceName) {
        if (error instanceof ApiException && ((ApiException) error).isQuota()) {
            return context.getString(R.string.error_source_quota);
        }
        if (error instanceof IOException) {
            return context.getString(R.string.error_source_unreachable, sourceName);
        }
        return context.getString(R.string.error_generic);
    }
}
