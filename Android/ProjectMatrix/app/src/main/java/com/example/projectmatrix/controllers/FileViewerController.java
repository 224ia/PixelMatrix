package com.example.projectmatrix.controllers;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import com.example.projectmatrix.R;
import com.example.projectmatrix.network.TcpClientManager;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;

public class FileViewerController {
    private static final String TAG = "FileViewerController";

    private final Activity activity;
    private final TcpClientManager tcpClientManager;

    private final LinearLayout filesLayout;

    private final PopupWindow filesListPopup;

    public FileViewerController(Activity activity, TcpClientManager tcpClientManager) {
        this.activity = activity;
        this.tcpClientManager = tcpClientManager;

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
                tcpClientManager.receiveBytes(this::showFilePreviews);
            }
        });
    }

    private void showFilePreviews(byte[] data) {
        String json = new String(data, StandardCharsets.UTF_8);
        Log.d(TAG, json);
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

            ImageView previewView = animFile.findViewById(R.id.previewView);
            previewView.setOnClickListener(v -> {

            });
//        }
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

        if (filesListPopup.isShowing()) {
            filesListPopup.dismiss();
        }
    }

    record RemoteFile(String type, String name, int size) {}
}
