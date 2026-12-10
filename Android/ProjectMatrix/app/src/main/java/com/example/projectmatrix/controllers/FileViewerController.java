package com.example.projectmatrix.controllers;

import android.app.Activity;
import android.app.RemoteAction;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Picture;
import android.graphics.drawable.ColorDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.RemoteViewsService;
import android.widget.ScrollView;
import android.widget.TextView;

import com.example.projectmatrix.Frame;
import com.example.projectmatrix.MatrixConverter;
import com.example.projectmatrix.R;
import com.example.projectmatrix.network.TcpClientManager;
import com.example.projectmatrix.views.PaintPanel;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

public class FileViewerController {
    private static final String TAG = "FileViewerController";

    private final Activity activity;
    private final TcpClientManager tcpClientManager;
    private final AnimationController animationController;
    private final PaintPanel paintPanel;

    private final LinearLayout filesLayout;

    private final PopupWindow filesListPopup;

    private final ImageView previewImageView;
    private final PopupWindow previewPopup;

    private final int PIXEL_COUNT = 16;

    private final Map<String, ArrayList<Frame>> animPreviewsLoadout;
    private final Map<String, Frame> imagePreviewsLoadout;

    private Thread animThread;
    private volatile int animationId = 0;

    public FileViewerController(Activity activity, TcpClientManager tcpClientManager, AnimationController animationController, PaintPanel paintPanel) {
        this.activity = activity;
        this.tcpClientManager = tcpClientManager;
        this.animationController = animationController;
        this.paintPanel = paintPanel;

        animPreviewsLoadout = new HashMap<>();
        imagePreviewsLoadout = new HashMap<>();

        View filesView = activity.getLayoutInflater().inflate(R.layout.files_layout, null);
        filesLayout = filesView.findViewById(R.id.linearLayout);

        filesListPopup = new PopupWindow(
                filesView,
                (int) (350 * activity.getResources().getDisplayMetrics().density),
                (int) (550 * activity.getResources().getDisplayMetrics().density),
                true
        );

        filesListPopup.setBackgroundDrawable(
                new ColorDrawable(Color.TRANSPARENT)
        );

        filesListPopup.setElevation(12f);

        filesListPopup.setOnDismissListener(filesLayout::removeAllViews);

        Button filesButton = activity.findViewById(R.id.filesButton);
        filesButton.setOnClickListener(v -> {
            if (filesListPopup.isShowing()) {
                filesListPopup.dismiss();
            } else {
                filesListPopup.showAtLocation(activity.findViewById(R.id.main), Gravity.CENTER, 0, 0);

                tcpClientManager.sendBytes(4, null);
                tcpClientManager.receiveBytes(0, this::showFilePreviews);
            }
        });

        View previewPopupView = activity.getLayoutInflater().inflate(R.layout.preview_layout, null);
        previewImageView = previewPopupView.findViewById(R.id.imageView);
        previewPopup = new PopupWindow(
                previewPopupView,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                true
        );
        previewPopup.setOnDismissListener(this::stopPreviewAnimation);
    }

    private void showFilePreviews(byte[] data) {
        String json = new String(data, StandardCharsets.UTF_8);
        try {
            JSONObject root = new JSONObject(json);
            JSONArray files = root.getJSONArray("files");

            for (int i = 0; i < files.length(); i++) {
                JSONObject file = files.getJSONObject(i);
                RemoteFile remoteFile = new RemoteFile(
                        file.getString("type"),
                        file.getString("name"),
                        file.getInt("size")
                );

                createFileView(remoteFile);
            }
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }

    private void createFileView(RemoteFile remoteFile) {
        activity.runOnUiThread(() -> {
//        if ("anim".equals(remoteFile.type)) {
            View animFile = activity.getLayoutInflater().inflate(R.layout.anim_file, filesLayout, false);
            filesLayout.addView(animFile);

            TextView nameText = animFile.findViewById(R.id.nameTextView);
            nameText.setText(String.format("%s: %s", remoteFile.type, remoteFile.name));

            Button useButton = animFile.findViewById(R.id.useButton);
            useButton.setOnClickListener(v -> sendChosenFile(remoteFile, 0));

            Button deleteButton = animFile.findViewById(R.id.deleteButton);
            deleteButton.setOnClickListener(v -> {
                sendChosenFile(remoteFile, 1);
                filesLayout.post(() -> filesLayout.removeView(animFile));
            });

            Button loadButton = animFile.findViewById(R.id.loadButton);
            loadButton.setOnClickListener(v -> ensureFileLoaded(remoteFile, success -> {
                if (!success) return;

                if ("image".equals(remoteFile.type)) {
                    Frame frame = imagePreviewsLoadout.get(remoteFile.name);
                    paintPanel.setMatrixColors(frame.pixels);

                } else if ("anim".equals(remoteFile.type)) {
                    ArrayList<Frame> frames = animPreviewsLoadout.get(remoteFile.name);

                    for (Frame frame : frames) {
                        animationController.addFrame(frame);
                    }

                    paintPanel.setMatrixColorsWithoutDrawing(frames.get(frames.size() - 1).pixels);
                }

                filesListPopup.dismiss();
            }));

            ImageView previewView = animFile.findViewById(R.id.previewView);
            previewView.setOnClickListener(v -> {
                ensureFileLoaded(remoteFile, success -> {
                    if (!success) return;

                    Frame firstFrame = getSavedFrame(remoteFile);
                    if (firstFrame == null) return;

                    previewView.setImageBitmap(firstFrame.bitmap);
                    previewImageView.setImageBitmap(firstFrame.bitmap);

                    previewPopup.showAtLocation(activity.findViewById(R.id.main), Gravity.CENTER, 0, 0);

                    if ("anim".equals(remoteFile.type)) {
                        previewAnimation(animPreviewsLoadout.get(remoteFile.name));
                    } else {
                        stopPreviewAnimation();
                    }
                });
            });
//        }
        });
    }

    private Frame getSavedFrame(RemoteFile file) {
        if ("image".equals(file.type)) {
            return imagePreviewsLoadout.get(file.name);
        }

        if ("anim".equals(file.type)) {
            ArrayList<Frame> frames = animPreviewsLoadout.get(file.name);
            return frames == null || frames.isEmpty() ? null : frames.get(0);
        }

        return null;
    }

    private void ensureFileLoaded(RemoteFile file, Consumer<Boolean> callback) {
        if (getSavedFrame(file) != null) {
            callback.accept(true);
            return;
        }

        sendChosenFile(file, 2);

        tcpClientManager.receiveBytes(1, data -> {
            boolean success = previewFile(data, file);

            activity.runOnUiThread(() -> callback.accept(success));
        });
    }

    private void sendChosenFile(RemoteFile remoteFile, int operationType) {
        byte[] nameBytes = remoteFile.name.getBytes(StandardCharsets.UTF_8);
        int len = nameBytes.length;

        byte[] data = new byte[4 + len];

        int i = 0;

        data[i++] = (byte) operationType;

        data[i++] = (byte) ("image".equals(remoteFile.type) ? 0 : 1);

        data[i++] = (byte) ((len >> 8) & 0xFF);
        data[i++] = (byte) (len & 0xFF);

        System.arraycopy(nameBytes, 0, data, i, len);

        tcpClientManager.sendBytes(6, data);
    }

    private boolean previewFile(byte[] data, RemoteFile remoteFile) {
        int length = data.length;
        final int frameSize = PIXEL_COUNT * PIXEL_COUNT * 3;

        if ("image".equals(remoteFile.type)) {
            if (length != frameSize) {
                Log.d(TAG, "Invalid image data size");
                return false;
            }

            int[] colors = MatrixConverter.convertByteArrayToColors(data);
            Bitmap bitmap = MatrixConverter.createBitmapFromByteArray(data, 256);

            Frame frame = new Frame(colors, data, bitmap);
            imagePreviewsLoadout.put(remoteFile.name, frame);

            return true;

        } else if ("anim".equals(remoteFile.type)) {
            if (length == 0 || length % (frameSize + 2) != 0) {
                Log.d(TAG, "Invalid anim data size");
                return false;
            }

            ArrayList<Frame> frames = new ArrayList<>();

            for (int i = 0; i < length; i += frameSize + 2) {
                byte[] frameBytes = new byte[frameSize];

                int delay = ((data[i] & 0xFF) << 8) | (data[i + 1] & 0xFF);

                System.arraycopy(data, i + 2, frameBytes, 0, frameSize);

                int[] colors = MatrixConverter.convertByteArrayToColors(frameBytes);
                Bitmap bitmap = MatrixConverter.createBitmapFromIntArray(colors, 256);

                frames.add(new Frame(colors, frameBytes, bitmap, delay));
            }

            animPreviewsLoadout.put(remoteFile.name, frames);
            return true;
        }

        return false;
    }

    private void stopPreviewAnimation() {
        animationId++;

        if (animThread != null) {
            animThread.interrupt();
            animThread = null;
        }
    }

    private void previewAnimation(ArrayList<Frame> frames) {
        stopPreviewAnimation();

        int currentId = animationId;

        animThread = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                for (Frame frame : frames) {
                    if (Thread.currentThread().isInterrupted()) return;

                    activity.runOnUiThread(() -> {
                        if (currentId == animationId) {
                            previewImageView.setImageBitmap(frame.bitmap);
                        }
                    });

                    try {
                        Thread.sleep(frame.delay);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }
        });

        animThread.start();
    }

    record RemoteFile(String type, String name, int size) {}
}
