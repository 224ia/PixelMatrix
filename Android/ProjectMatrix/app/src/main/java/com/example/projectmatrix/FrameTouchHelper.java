package com.example.projectmatrix;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;

public class FrameTouchHelper extends ItemTouchHelper.Callback {

    private final FrameAdapter adapter;
    private final ArrayList<Frame> frames;

    public FrameTouchHelper(FrameAdapter adapter, ArrayList<Frame> frames) {
        this.adapter = adapter;
        this.frames = frames;
    }

    @Override
    public int getMovementFlags(
            @NonNull RecyclerView recyclerView,
            @NonNull RecyclerView.ViewHolder viewHolder) {

        int dragFlags = ItemTouchHelper.UP | ItemTouchHelper.DOWN;
        int swipeFlags = 0;

        return makeMovementFlags(dragFlags, swipeFlags);
    }

    @Override
    public boolean onMove(
            @NonNull RecyclerView recyclerView,
            @NonNull RecyclerView.ViewHolder source,
            @NonNull RecyclerView.ViewHolder target) {

        int from = source.getBindingAdapterPosition();
        int to = target.getBindingAdapterPosition();

        if (from == RecyclerView.NO_POSITION ||
                to == RecyclerView.NO_POSITION) {
            return false;
        }

        Collections.swap(frames, from, to);
        adapter.notifyItemMoved(from, to);

        return true;
    }

    @Override
    public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
    }
}