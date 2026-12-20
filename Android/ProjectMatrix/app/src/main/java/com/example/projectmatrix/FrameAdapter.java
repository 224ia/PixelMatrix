package com.example.projectmatrix;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.projectmatrix.controllers.FrameList;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.function.Consumer;

public class FrameAdapter extends ListAdapter<FrameAdapter.FrameItem, FrameAdapter.FrameViewHolder> {
    public interface Callbacks {
        void onSelected(int index);
        void onDelayChanged(int index, int delay);
    }

    private Callbacks callbacks;

    private static final int selectedColor = Color.parseColor("#80383838");
    private View selectedView;

    private static final DiffUtil.ItemCallback<FrameItem> DIFF = new DiffUtil.ItemCallback<>() {
        @Override public boolean areItemsTheSame(@NonNull FrameItem a, @NonNull FrameItem b) {
            return a.frame().id() == b.frame().id();
        }
        @Override public boolean areContentsTheSame(@NonNull FrameItem a, @NonNull FrameItem b) {
            return a.selected() == b.selected()
                    && a.frame().delay() == b.frame().delay()
                    && Arrays.equals(a.frame().pixels(), b.frame().pixels());
        }
    };

    public FrameAdapter(Callbacks callbacks) {
        super(DIFF);
        this.callbacks = callbacks;
    }

    @NonNull
    @Override
    public FrameViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_frame, parent, false);

        return new FrameViewHolder(view, callbacks);
    }

    @Override
    public void onBindViewHolder(@NonNull FrameViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    public record FrameItem(Frame frame, boolean selected) {}

    static class FrameViewHolder extends RecyclerView.ViewHolder {
        View itemView;
        ImageView image;
        EditText delay;

        public FrameViewHolder(@NonNull View itemView, Callbacks callbacks) {
            super(itemView);

            this.itemView = itemView;
            image = itemView.findViewById(R.id.frameImage);
            delay = itemView.findViewById(R.id.delayEditText);

            itemView.setOnClickListener(v -> {
                int p = getBindingAdapterPosition();
                if (p != RecyclerView.NO_POSITION) callbacks.onSelected(p);
            });

            delay.addTextChangedListener(new TextWatcher() {
                @Override
                public void afterTextChanged(Editable s) {
                    if (s.length() == 0) return;
                    int p = getBindingAdapterPosition();
                    if (p != RecyclerView.NO_POSITION) callbacks.onSelected(p);
                    callbacks.onDelayChanged(p, Integer.parseInt(s.toString()));
                }

                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {

                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {

                }
            });
        }

        void bind(FrameItem item) {
            Bitmap bitmap = Bitmap.createBitmap(item.frame.pixels(), 16, 16, Bitmap.Config.ARGB_8888);
            BitmapDrawable drawable = new BitmapDrawable(itemView.getResources(), bitmap);
            drawable.setFilterBitmap(false);
            image.setImageDrawable(drawable);

            delay.setText(String.valueOf(item.frame.delay()));

            if (item.selected) {
                itemView.setBackgroundColor(selectedColor);
            } else {
                itemView.setBackground(null);
            }
        }
    }
}