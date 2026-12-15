package com.example.libra.ui.auth;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.RecyclerView;

import com.example.libra.R;

/** Tiga halaman onboarding: Discover More, Organize Better, Read With Purpose. */
final class OnboardingPagerAdapter extends RecyclerView.Adapter<OnboardingPagerAdapter.Holder> {
    private static final class Page {
        @DrawableRes final int art;
        @StringRes final int title;
        @StringRes final int body;

        Page(@DrawableRes int art, @StringRes int title, @StringRes int body) {
            this.art = art;
            this.title = title;
            this.body = body;
        }
    }

    private static final Page[] PAGES = {
            new Page(R.drawable.ill_onboarding_1, R.string.onboarding_title_1, R.string.onboarding_body_1),
            new Page(R.drawable.ill_onboarding_2, R.string.onboarding_title_2, R.string.onboarding_body_2),
            new Page(R.drawable.ill_onboarding_3, R.string.onboarding_title_3, R.string.onboarding_body_3)
    };

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_onboarding_page, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Page page = PAGES[position];
        holder.art.setImageResource(page.art);
        holder.headline.setText(page.title);
        holder.body.setText(page.body);
    }

    @Override
    public int getItemCount() {
        return PAGES.length;
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final ImageView art;
        final TextView headline;
        final TextView body;

        Holder(@NonNull View itemView) {
            super(itemView);
            art = itemView.findViewById(R.id.img_art);
            headline = itemView.findViewById(R.id.text_headline);
            body = itemView.findViewById(R.id.text_body);
        }
    }
}
