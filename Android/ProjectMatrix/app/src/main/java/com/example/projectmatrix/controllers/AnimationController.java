package com.example.projectmatrix.controllers;

import android.app.Activity;
import android.graphics.Bitmap;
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

import com.example.projectmatrix.Frame;
import com.example.projectmatrix.FrameAdapter;
import com.example.projectmatrix.FrameTouchHelper;
import com.example.projectmatrix.MatrixConverter;
import com.example.projectmatrix.views.PaintPanel;
import com.example.projectmatrix.R;
import com.example.projectmatrix.network.TcpClientManager;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

public class AnimationController {
    private static final String TAG = "AnimationController";

    private final PaintPanel paintPanel;
    private final TcpClientManager tcpClientManager;

    private final Button sendAnimationButton;

    private final FrameAdapter adapter;

    private final ArrayList<Frame> frames;
    private Frame curFrame;

    private final int PIXEL_COUNT = 16;

    public AnimationController(Activity activity, PaintPanel paintPanel, TcpClientManager tcpClientManager) {
        this.paintPanel = paintPanel;
        this.tcpClientManager = tcpClientManager;

        frames = new ArrayList<>();

        Button addFrameButton = activity.findViewById(R.id.addFrameButton);
        addFrameButton.setOnClickListener(v -> addFrame(null));

        sendAnimationButton = activity.findViewById(R.id.sendAnimationButton);

        View animFrames = activity.getLayoutInflater().inflate(R.layout.animation_frames, null);

        RecyclerView recyclerView = animFrames.findViewById(R.id.recyclerView);

        adapter = new FrameAdapter(frames);
        adapter.setClickCallback(frame -> {
            paintPanel.setMatrixColors(frame.pixels);
            curFrame = frame;
        });

        recyclerView.setAdapter(adapter);
        recyclerView.setLayoutManager(
                new LinearLayoutManager(activity, LinearLayoutManager.VERTICAL, false)
        );

        ItemTouchHelper touchHelper = new ItemTouchHelper(
                new FrameTouchHelper(adapter, frames)
        );

        touchHelper.attachToRecyclerView(recyclerView);

        PopupWindow animFramesPopup = new PopupWindow(
                animFrames,
                (int) (300 * activity.getResources().getDisplayMetrics().density),
                (int) (400 * activity.getResources().getDisplayMetrics().density),
                true
        );

        animFramesPopup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        animFramesPopup.setElevation(12f);

        Button specialButton = activity.findViewById(R.id.specialButton);
        specialButton.setOnClickListener(v -> {
            if (animFramesPopup.isShowing()) {
                animFramesPopup.dismiss();
            } else {
                animFramesPopup.showAtLocation(activity.findViewById(R.id.main), Gravity.CENTER, 0, 0);
            }
        });
    }

    public void setButtonListener(View.OnClickListener listener) {
        sendAnimationButton.setOnClickListener(listener);
    }

    public void addFrame(Frame frame) {
        if (frame == null) {
            int[] matrixColors = paintPanel.getMatrixColors();
            byte[] frameBytes = MatrixConverter.convertMatrixToByteArray(matrixColors);

            Bitmap bitmap = MatrixConverter.createBitmapFromIntArray(matrixColors, 256);
            frames.add(new Frame(matrixColors, frameBytes, bitmap, 200));
        } else {
            frames.add(frame);
        }

        adapter.notifyItemChanged(frames.size() - 1);
    }

    public void sendAnimation(String name) {
        int frameSize = PIXEL_COUNT * PIXEL_COUNT * 3;

        byte[] nameBytes = name.getBytes(StandardCharsets.UTF_8);
        int len = nameBytes.length;

        int framesCount = frames.size();

        int dataLen = 0;
        dataLen += 2; // Name length
        dataLen += len; // Name
        dataLen += 1; // Frames count
        dataLen += frames.size() * (frameSize + 2); // Frames data (delay after this frame and pixel colors)
        byte[] data = new byte[dataLen];

        int i = 0;

        data[i++] = (byte) ((len >> 8) & 0xFF);
        data[i++] = (byte) (len & 0xFF);

        System.arraycopy(nameBytes, 0, data, i, len);
        i += len;

        data[i++] = (byte) framesCount;

        for (Frame frame : frames) {
            data[i++] = (byte) ((frame.delay >> 8) & 0xFF);
            data[i++] = (byte) (frame.delay & 0xFF);

            System.arraycopy(frame.byteArray, 0, data, i, frameSize);
            i += frameSize;
        }
        frames.clear();
        curFrame = null;
        adapter.notifyItemRangeRemoved(0, framesCount);

        tcpClientManager.sendBytes(2, data);
    }
}
