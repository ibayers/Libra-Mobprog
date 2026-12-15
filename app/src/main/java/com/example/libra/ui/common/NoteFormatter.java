package com.example.libra.ui.common;

import android.content.Context;
import android.os.Build;
import android.text.Editable;
import android.text.Html;
import android.text.Spannable;
import android.text.Selection;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextPaint;
import android.text.style.BulletSpan;
import android.text.style.QuoteSpan;
import android.text.style.StyleSpan;
import android.graphics.Typeface;
import android.text.style.MetricAffectingSpan;
import android.widget.EditText;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import com.example.libra.R;
import java.util.TreeSet;
import java.util.function.Supplier;

/**
 * Catatan disimpan sebagai HTML; gaya kaya memakai Span bawaan Android.
 * Tidak ada tautan: tautan tidak bisa dibuka dari editor.
 */
public final class NoteFormatter {
    private NoteFormatter() {}

    /**
     * Serializer sendiri, bukan Html.toHtml: di API 35 Html.toHtml tidak memancarkan
     * {@code <ul><li>} untuk BulletSpan sehingga daftar hilang saat note dibuka kembali.
     * Editor hanya membuat empat gaya (tebal, miring, daftar, kutipan) — bentuk HTML-nya
     * sederhana dan dariHtml(LEGACY) mem-parsing semuanya kembali.
     */
    public static String toHtml(Editable text) {
        StringBuilder out = new StringBuilder();
        int length = text.length();
        int lineStart = 0;
        while (lineStart < length) {
            int lineEnd = lineStart;
            while (lineEnd < length && text.charAt(lineEnd) != '\n') {
                lineEnd++;
            }
            appendLine(out, text, lineStart, lineEnd);
            lineStart = lineEnd + 1;
        }
        if (out.length() == 0) {
            out.append("<p></p>");
        }
        return out.toString();
    }

    private static void appendLine(StringBuilder out, Editable text, int start, int end) {
        if (start == end) {
            out.append("<br>\n");
            return;
        }
        boolean bullet = coversLine(text, BulletSpan.class, start, end);
        boolean quote = coversLine(text, QuoteSpan.class, start, end);
        if (bullet) {
            out.append("<ul><li dir=\"ltr\">");
        } else if (quote) {
            out.append("<blockquote><p dir=\"ltr\">");
        } else {
            out.append("<p dir=\"ltr\">");
        }
        appendInline(out, text, start, end);
        if (bullet) {
            out.append("</li></ul>\n");
        } else if (quote) {
            out.append("</p></blockquote>\n");
        } else {
            out.append("</p>\n");
        }
    }

    /** Span menutup seluruh baris (ujung span boleh melewati baris barunya). */
    private static boolean coversLine(Editable text, Class<?> type, int start, int end) {
        for (Object span : text.getSpans(start, end, type)) {
            if (text.getSpanStart(span) <= start && text.getSpanEnd(span) >= end) {
                return true;
            }
        }
        return false;
    }

    /** Teks baris dengan tag b/i dari StyleSpan yang menutup tiap segmen. */
    private static void appendInline(StringBuilder out, Editable text, int start, int end) {
        TreeSet<Integer> bounds = new TreeSet<>();
        bounds.add(start);
        bounds.add(end);
        for (StyleSpan span : text.getSpans(start, end, StyleSpan.class)) {
            int s = Math.max(start, text.getSpanStart(span));
            int e = Math.min(end, text.getSpanEnd(span));
            if (e > s) {
                bounds.add(s);
                bounds.add(e);
            }
        }
        Integer[] points = bounds.toArray(new Integer[0]);
        for (int i = 0; i < points.length - 1; i++) {
            int segStart = points[i];
            int segEnd = points[i + 1];
            boolean bold = false;
            boolean italic = false;
            for (StyleSpan span : text.getSpans(segStart, segEnd, StyleSpan.class)) {
                if (text.getSpanStart(span) <= segStart && text.getSpanEnd(span) >= segEnd) {
                    bold |= span.getStyle() == Typeface.BOLD || span.getStyle() == Typeface.BOLD_ITALIC;
                    italic |= span.getStyle() == Typeface.ITALIC || span.getStyle() == Typeface.BOLD_ITALIC;
                }
            }
            if (bold) {
                out.append("<b>");
            }
            if (italic) {
                out.append("<i>");
            }
            out.append(TextUtils.htmlEncode(text.subSequence(segStart, segEnd).toString()));
            if (italic) {
                out.append("</i>");
            }
            if (bold) {
                out.append("</b>");
            }
        }
    }

    /** Html.fromHtml membuat QuoteSpan bawaan; ganti dengan garis rose ala Libra. */
    public static Spanned fromHtml(String html, Context context) {
        Spannable span = (Spannable) Html.fromHtml(html == null ? "" : html, Html.FROM_HTML_MODE_LEGACY);
        QuoteSpan styled = quoteSpan(context);
        for (QuoteSpan old : span.getSpans(0, span.length(), QuoteSpan.class)) {
            int start = span.getSpanStart(old), end = span.getSpanEnd(old);
            span.removeSpan(old);
            span.setSpan(styled, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        styleQuotes(span, context);
        return span;
    }

    /** Garis vertikal rose di kiri kutipan. */
    public static QuoteSpan quoteSpan(Context context) {
        int color = ContextCompat.getColor(context, R.color.libra_rose);
        float density = context.getResources().getDisplayMetrics().density;
        return Build.VERSION.SDK_INT >= 28
                ? new QuoteSpan(color, Math.round(3 * density), Math.round(12 * density))
                : new QuoteSpan(color);
    }

    public static int wordCount(CharSequence text) {
        String t = text == null ? "" : text.toString().trim();
        return t.isEmpty() ? 0 : t.split("\\s+").length;
    }

    /** Menyalakan/mematikan gaya pada teks yang dipilih. */
    public static void toggleStyle(Editable text, int typeface) {
        int start = Math.max(0, Selection.getSelectionStart(text)),
                end = Math.max(0, Selection.getSelectionEnd(text));
        if (start == end) {
            return;
        }
        for (StyleSpan span : text.getSpans(start, end, StyleSpan.class)) {
            if (span.getStyle() == typeface) {
                text.removeSpan(span);
                return;
            }
        }
        text.setSpan(new StyleSpan(typeface), start, end, Spanned.SPAN_EXCLUSIVE_INCLUSIVE);
    }

    /** Daftar butir, diterapkan per baris pada paragraf yang disentuh seleksi. */
    public static void toggleBullet(EditText body) {
        toggleParagraph(body, BulletSpan.class, BulletSpan::new);
    }

    /** Kutipan, diterapkan pada paragraf yang disentuh seleksi. */
    public static void toggleQuote(EditText body, Context context) {
        toggleParagraph(body, QuoteSpan.class, () -> quoteSpan(context));
        styleQuotes(body.getEditableText(), context);
    }

    private static <T> void toggleParagraph(EditText body, Class<T> type, Supplier<T> factory) {
        Editable text = body.getEditableText();
        int a = Math.max(0, Math.min(Selection.getSelectionStart(text), Selection.getSelectionEnd(text)));
        int b = Math.max(0, Math.max(Selection.getSelectionStart(text), Selection.getSelectionEnd(text)));
        while (a > 0 && text.charAt(a - 1) != '\n') a--;
        while (b < text.length() && text.charAt(b) != '\n') b++;
        T[] existing = text.getSpans(a, b, type);
        if (existing.length > 0) {
            for (T span : existing) {
                text.removeSpan(span);
            }
            return;
        }
        int offset = a;
        for (String line : text.subSequence(a, b).toString().split("\n", -1)) {
            if (!line.trim().isEmpty()) {
                // Span paragraf mencakup baris barunya ('\n'), sesuai konvensi Android: tanpa itu
                // Html.toHtml tidak mengenali bullet dan daftar hilang saat note dibuka kembali.
                int lineEnd = offset + line.length();
                if (lineEnd < text.length() && text.charAt(lineEnd) == '\n') {
                    lineEnd++;
                }
                text.setSpan(factory.get(), offset, lineEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            offset += line.length() + 1;
        }
    }

    /** Tampilan teks kutipan: warna blush dengan font Lora. Bukan span bawaan, jadi tidak ikut tersimpan di HTML. */
    static final class QuoteLookSpan extends MetricAffectingSpan {
        private final int color;
        private final Typeface typeface;

        QuoteLookSpan(int color, Typeface typeface) {
            this.color = color;
            this.typeface = typeface;
        }

        @Override
        public void updateMeasureState(TextPaint paint) {
            paint.setTypeface(typeface);
        }

        @Override
        public void updateDrawState(TextPaint paint) {
            paint.setTypeface(typeface);
            paint.setColor(color);
        }
    }

    /** Menyelaraskan tampilan teks kutipan (blush + Lora) dengan QuoteSpan yang ada. */
    public static void styleQuotes(Spannable span, Context context) {
        for (QuoteLookSpan look : span.getSpans(0, span.length(), QuoteLookSpan.class)) {
            span.removeSpan(look);
        }
        int color = ContextCompat.getColor(context, R.color.libra_blush);
        Typeface lora = ResourcesCompat.getFont(context, R.font.lora_regular);
        for (QuoteSpan quote : span.getSpans(0, span.length(), QuoteSpan.class)) {
            span.setSpan(new QuoteLookSpan(color, lora), span.getSpanStart(quote), span.getSpanEnd(quote),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }
}
