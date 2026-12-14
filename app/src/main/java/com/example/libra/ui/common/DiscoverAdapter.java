package com.example.libra.ui.common;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.libra.R;
import com.example.libra.data.model.Book;
import com.example.libra.data.model.Reference;

import java.util.ArrayList;
import java.util.List;

/** Daftar hasil Discover: grid kartu buku dan kartu artikel. */
public final class DiscoverAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    /** Saat daftar digulir sampai tiga item dari akhir, minta halaman berikutnya. */
    private static final int LOAD_MORE_THRESHOLD = 3;
    private static final int BOOK = 0;
    private static final int PAPER = 1;

    public interface Listener {
        void onBookClick(Book book);

        void onPaperClick(Reference paper);

        void onSavePaper(Reference paper);

        void onLoadMore();
    }

    private final List<Object> items = new ArrayList<>();
    private final Listener listener;

    public DiscoverAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<Object> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position) instanceof Book ? BOOK : PAPER;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return new RecyclerView.ViewHolder(inflater.inflate(
                viewType == BOOK ? R.layout.item_book_cover : R.layout.item_paper, parent, false)) {};
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (position >= getItemCount() - LOAD_MORE_THRESHOLD) {
            listener.onLoadMore();
        }
        Object item = items.get(position);
        if (item instanceof Book) {
            bindBook(holder.itemView, (Book) item);
        } else {
            bindPaper(holder.itemView, (Reference) item);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private void bindBook(View view, Book book) {
        Covers.text((ViewGroup) view.findViewById(R.id.cover), book.title, book.authorText());
        ((TextView) view.findViewById(R.id.text_title)).setText(book.title);
        String category = book.categories.isEmpty() ? "" : book.categories.get(0) + " · ";
        String year = book.year == null ? "" : String.valueOf(book.year);
        ((TextView) view.findViewById(R.id.text_meta)).setText(category + year);
        view.setOnClickListener(v -> listener.onBookClick(book));
    }

    private void bindPaper(View view, Reference paper) {
        view.findViewById(R.id.badge_oa).setVisibility(paper.openAccess ? View.VISIBLE : View.GONE);
        ((TextView) view.findViewById(R.id.text_title)).setText(paper.title);
        ((TextView) view.findViewById(R.id.text_authors)).setText(paper.shortAuthors());
        ((TextView) view.findViewById(R.id.text_venue_year)).setText(paper.venueAndYear());
        TextView doi = view.findViewById(R.id.text_doi);
        doi.setVisibility(paper.doi.isEmpty() ? View.GONE : View.VISIBLE);
        doi.setText("doi:" + paper.doi);
        view.setOnClickListener(v -> listener.onPaperClick(paper));
        view.findViewById(R.id.btn_save).setOnClickListener(v -> listener.onSavePaper(paper));
    }
}
