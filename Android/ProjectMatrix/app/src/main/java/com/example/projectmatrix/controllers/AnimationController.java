package com.example.projectmatrix.controllers;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.PopupWindow;

import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.projectmatrix.states.EditorState;
import com.example.projectmatrix.views.frame_adapter.FrameAdapter;
import com.example.projectmatrix.views.frame_adapter.FrameTouchHelper;
import com.example.projectmatrix.R;

import java.util.ArrayList;
import java.util.List;

public class AnimationController {
    public interface Animation {
        void addFrame();
        void onFrameSelected(int index);
        void onDelayChanged(int index, int delay);
        void onMove(int from, int to);
    }

    private static final String TAG = "AnimationController";

    private final FrameAdapter adapter;

    public AnimationController(Activity activity, Animation callback) {
        Button addFrameButton = activity.findViewById(R.id.addFrameButton);
        addFrameButton.setOnClickListener(v -> callback.addFrame());

        View animFrames = activity.getLayoutInflater().inflate(R.layout.animation_frames, null);

        RecyclerView recyclerView = animFrames.findViewById(R.id.recyclerView);

        adapter = new FrameAdapter(new FrameAdapter.Callbacks() {
            @Override public void onSelected(int index) { callback.onFrameSelected(index); }
            @Override public void onDelayChanged(int index, int delay) { callback.onDelayChanged(index, delay); }
        });

        recyclerView.setAdapter(adapter);
        recyclerView.setLayoutManager(
                new LinearLayoutManager(activity, LinearLayoutManager.VERTICAL, false)
        );

        ItemTouchHelper touchHelper = new ItemTouchHelper(new FrameTouchHelper(callback::onMove));
        touchHelper.attachToRecyclerView(recyclerView);

        PopupWindow animFramesPopup = new PopupWindow(
                animFrames,
                (int) (300 * activity.getResources().getDisplayMetrics().density),
                (int) (400 * activity.getResources().getDisplayMetrics().density),
                true
        );

        animFramesPopup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        animFramesPopup.setElevation(12f);

        Button openFramesButton = activity.findViewById(R.id.openFramesList);
        openFramesButton.setOnClickListener(v -> {
            if (animFramesPopup.isShowing()) {
                animFramesPopup.dismiss();
            } else {
                animFramesPopup.showAtLocation(activity.findViewById(R.id.main), Gravity.CENTER, 0, 0);
            }
        });
    }

    public void render(EditorState s) {
        List<FrameAdapter.FrameItem> items = new ArrayList<>();
        for (int i = 0; i < s.frames().size(); i++) {
            items.add(new FrameAdapter.FrameItem(s.frames().get(i), i == s.selectedIndex()));
        }
        adapter.submitList(items);
    }
}
