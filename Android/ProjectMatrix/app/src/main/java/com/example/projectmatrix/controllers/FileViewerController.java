package com.example.projectmatrix.controllers;

import android.app.Activity;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import com.example.projectmatrix.records.FileContent;
import com.example.projectmatrix.records.Frame;
import com.example.projectmatrix.R;
import com.example.projectmatrix.records.RemoteFile;
import com.example.projectmatrix.main.PixelEditor;
import com.example.projectmatrix.states.FilesState;

import java.util.List;
import java.util.Map;

public class FileViewerController {
    public interface Actions {
        void onOpen();
        void onClose();
        void onUse(RemoteFile remoteFile);
        void onDelete(RemoteFile remoteFile);
        void onLoad(RemoteFile remoteFile);
        void onPreviewRequested(RemoteFile remoteFile);
        void onPreviewClosed();
    }

    private static final String TAG = "FileViewerController";

    private static final int MIN_DELAY = 50;

    private final Activity activity;
    private final View anchor;

    private final LinearLayout filesLayout;

    private final PopupWindow filesListPopup;

    private final PopupWindow previewPopup;
    private final ImageView previewImageView;

    private boolean listOpen, previewOpen;
    private FileContent shownAnimation;

    private final Actions actions;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable tick;

    public FileViewerController(Activity activity, Actions actions) {
        this.activity = activity;
        this.actions = actions;

        anchor = activity.findViewById(R.id.main);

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

        filesListPopup.setOnDismissListener(actions::onClose);

        Button filesButton = activity.findViewById(R.id.filesButton);
        filesButton.setOnClickListener(v -> {
            if (filesListPopup.isShowing()) {
                filesListPopup.dismiss();
            } else {
                filesListPopup.showAtLocation(activity.findViewById(R.id.main), Gravity.CENTER, 0, 0);
                actions.onOpen();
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
        previewPopup.setOnDismissListener(actions::onPreviewClosed);
    }

    public void render(FilesState s) {
        listPopupOpen(s.filesOpen());
        if (s.filesOpen() && s.remoteFiles() != null) showFilePreviews(s.remoteFiles(), s.cache());
        previewPopupOpen(s.preview() != null);
        if (s.preview() != null && s.preview() != shownAnimation) {
            shownAnimation = s.preview();
            startAnimation(s.preview().frames());
        }
    }

    private void listPopupOpen(boolean open) {
        if (listOpen == open) return;
        listOpen = open;
        if (open) {
            filesListPopup.showAtLocation(anchor, Gravity.CENTER, 0, 0);
        } else {
            filesListPopup.dismiss();
        }
    }

    private void previewPopupOpen(boolean open) {
        if (previewOpen == open) return;
        previewOpen = open;
        if (open) {
            previewPopup.showAtLocation(anchor, Gravity.CENTER, 0, 0);
        } else {
            previewPopup.dismiss();
        }
    }

    private void showFilePreviews(List<RemoteFile> remoteFiles, Map<String, FileContent> cache) {
        filesLayout.removeAllViews();
        for (RemoteFile remoteFile : remoteFiles) {
            View animFile = activity.getLayoutInflater().inflate(R.layout.anim_file, filesLayout, false);
            filesLayout.addView(animFile);

            ((TextView) animFile.findViewById(R.id.nameTextView)).setText(remoteFile.getDisplayName());

            animFile.findViewById(R.id.useButton).setOnClickListener(v -> actions.onUse(remoteFile));
            animFile.findViewById(R.id.deleteButton).setOnClickListener(v -> actions.onDelete(remoteFile));
            animFile.findViewById(R.id.loadButton).setOnClickListener(v -> actions.onLoad(remoteFile));

            ImageView preview = animFile.findViewById(R.id.previewView);
            preview.setOnClickListener(v -> actions.onPreviewRequested(remoteFile));

            if (cache == null) continue;
            FileContent file = cache.get(remoteFile.getKey());
            if (file == null) continue;
            Frame frame = file.frames().get(file.frames().size() - 1);
            preview.setImageDrawable(createPixelBitmap(activity.getResources(), frame.pixels()));
        }
    }

    private BitmapDrawable createPixelBitmap(Resources resources, int[] pixels) {
        Bitmap bitmap = Bitmap.createBitmap(pixels, PixelEditor.SIZE, PixelEditor.SIZE, Bitmap.Config.ARGB_8888);
        BitmapDrawable drawable = new BitmapDrawable(resources, bitmap);
        drawable.setFilterBitmap(false);
        return drawable;
    }

    private void startAnimation(List<Frame> frames) {
        stopAnimation();
        previewImageView.setImageDrawable(createPixelBitmap(activity.getResources(), frames.get(0).pixels()));

        if (frames.size() < 2) return;

        final int[] i = {0};
        tick = new Runnable() {
            @Override
            public void run() {
                Frame frame = frames.get(i[0]);
                previewImageView.setImageDrawable(createPixelBitmap(activity.getResources(), frame.pixels()));
                i[0] = (i[0] + 1) % frames.size();
                handler.postDelayed(this, Math.max(MIN_DELAY, frame.delay()));
            }
        };
        handler.post(tick);
    }

    private void stopAnimation() {
        if (tick == null) return;
        handler.removeCallbacks(tick);
        tick = null;
    }
}
