package com.example.projectmatrix;

import android.graphics.Bitmap;
import android.graphics.Color;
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
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.function.Consumer;

public class FrameAdapter extends RecyclerView.Adapter<FrameAdapter.FrameViewHolder> {

    private final ArrayList<Frame> frames;

    private Consumer<Frame> clickCallback;

    private static final int selectedColor = Color.parseColor("#80383838");
    private View selectedView;

    public void setClickCallback(Consumer<Frame> clickCallback) {
        this.clickCallback = clickCallback;
    }

    public FrameAdapter(ArrayList<Frame> frames) {
        this.frames = frames;
    }

    @NonNull
    @Override
    public FrameViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_frame, parent, false);

        return new FrameViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FrameViewHolder holder, int position) {
        Frame frame = frames.get(position);

        holder.image.setImageBitmap(frame.bitmap);
        holder.delay.setText(String.valueOf(frame.delay));

        holder.itemView.setOnClickListener(v -> {
            if (clickCallback != null) clickCallback.accept(frame);
            if (selectedView != null) selectedView.setBackground(null);
            holder.itemView.setBackgroundColor(selectedColor);
            selectedView = holder.itemView;
        });

        holder.delay.addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                if (s.length() == 0) return;
                frame.delay = Integer.parseInt(s.toString());
            }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

            }
        });
    }

    @Override
    public int getItemCount() {
        return frames.size();
    }

    static class FrameViewHolder extends RecyclerView.ViewHolder {
        View itemView;
        ImageView image;
        EditText delay;

        public FrameViewHolder(@NonNull View itemView) {
            super(itemView);

            this.itemView = itemView;
            image = itemView.findViewById(R.id.frameImage);
            delay = itemView.findViewById(R.id.delayEditText);
        }
    }
}