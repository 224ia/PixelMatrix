package com.example.projectmatrix;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.function.BiConsumer;

public class FrameTouchHelper extends ItemTouchHelper.Callback {
    private final BiConsumer<Integer, Integer> onMove;

    public FrameTouchHelper(BiConsumer<Integer, Integer> onMove) {
        this.onMove = onMove;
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

        if (from == RecyclerView.NO_POSITION || to == RecyclerView.NO_POSITION) {
            return false;
        }

        onMove.accept(from, to);

        return true;
    }

    @Override
    public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
    }
}