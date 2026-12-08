package com.example.projectmatrix.controllers;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Build;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.PopupWindow;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.widget.AppCompatEditText;

import com.example.projectmatrix.MatrixConverter;
import com.example.projectmatrix.network.TcpClientManager;
import com.example.projectmatrix.views.PaintPanel;
import com.example.projectmatrix.R;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ImageController {
    private final ComponentActivity activity;
    private final PaintPanel paintPanel;
    private final TcpClientManager tcpClientManager;

    private final Button sendImageButton;

    private final int PIXEL_COUNT = 16;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final ActivityResultLauncher<Intent> fileChooserLauncher;
    private final ActivityResultLauncher<String> createFileLauncher;

    private int size = 16;

    public ImageController(ComponentActivity activity, PaintPanel paintPanel, TcpClientManager tcpClientManager) {
        this.activity = activity;
        this.paintPanel = paintPanel;
        this.tcpClientManager = tcpClientManager;

        fileChooserLauncher = registerFileChooserLauncher();
        createFileLauncher = registerCreateFileLauncher();

        Button addImageButton = activity.findViewById(R.id.addImageButton);
        addImageButton.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);

            intent.setType("image/*");

            fileChooserLauncher.launch(intent);
        });

        View saveMenuView = activity.getLayoutInflater().inflate(R.layout.save_image_menu, null);

        TextView sizeTextView = saveMenuView.findViewById(R.id.sizeTextView);
        AppCompatEditText sizeEditText = saveMenuView.findViewById(R.id.sizeEditText);
        sizeEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                if (s.length() == 0) return;
                size = Integer.parseInt(s.toString());
                sizeTextView.setText(String.format(Locale.getDefault(), "%dx%dpx", size, size));
            }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

            }
        });
        Button saveButton = saveMenuView.findViewById(R.id.saveButton);

        PopupWindow saveMenuPopup = new PopupWindow(
                saveMenuView,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                true
        );

        saveButton.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);

            intent.setType("image/*");

            createFileLauncher.launch("Image.png");

            if (saveMenuPopup.isShowing()) {
                saveMenuPopup.dismiss();
            }
        });

        Button saveImageButton = activity.findViewById(R.id.saveImageButton);
        saveImageButton.setOnClickListener(v -> {
            if (saveMenuPopup.isShowing()) {
                saveMenuPopup.dismiss();
            } else {
                saveMenuPopup.showAtLocation(activity.findViewById(R.id.main), Gravity.CENTER, 0, 0);
            }
        });

        sendImageButton = activity.findViewById(R.id.sendImageButton);
    }

    public void setButtonListener(View.OnClickListener listener) {
        sendImageButton.setOnClickListener(listener);
    }

    private ActivityResultLauncher<Intent> registerFileChooserLauncher() {
        return activity.registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        final Uri fileUri = result.getData().getData();
                        if (fileUri != null) {
                            executor.execute(() -> processSelectedFile(fileUri));
                        }
                    }
                }
        );
    }

    private ActivityResultLauncher<String> registerCreateFileLauncher() {
        return activity.registerForActivityResult(
                new ActivityResultContracts.CreateDocument("image/png"),
                uri -> {
                    if (uri != null) {
                        try {
                            OutputStream outputStream = activity.getContentResolver().openOutputStream(uri);
                            saveImage(outputStream, size);
                        } catch (FileNotFoundException e) {
                            Log.e("JavaIO", "File not found while saving image: " + e.getMessage());
                        }
                    }
                }
        );
    }

    private void processSelectedFile(Uri uri) {
        try {
            Bitmap bitmap;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.Source source = ImageDecoder.createSource(activity.getContentResolver(), uri);
                bitmap = ImageDecoder.decodeBitmap(source, (decoder, info, src) -> {
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                });
            } else {
                try (InputStream inputStream = activity.getContentResolver().openInputStream(uri)) {
                    bitmap = BitmapFactory.decodeStream(inputStream);
                }
            }
            loadImage(bitmap);
        } catch (Exception e) {
            Log.e("SelectFile", e.toString());
        }
    }

    public void loadImage(Bitmap bitmap) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return;

        float kWidth = (float) bitmap.getWidth() / 16;
        float kHeight = (float) bitmap.getHeight() / 16;
        if (kWidth < 1 || kHeight < 1) return;

        int[] matrixColors = paintPanel.getMatrixColors();
        int[] imageMatrix = new int[matrixColors.length];

        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                float r = 0, g = 0, b = 0;
                int xStart = Math.round(x * kWidth), xEnd = Math.round((x + 1) * kWidth);
                int yStart = Math.round(y * kHeight), yEnd = Math.round((y + 1) * kHeight);
                for (int x1 = xStart; x1 < xEnd; x1++) {
                    for (int y1 = yStart; y1 < yEnd; y1++) {
                        Color color = bitmap.getColor(x1, y1);
                        r += color.red();
                        g += color.green();
                        b += color.blue();
                    }
                }
                int kPixel = (xEnd - xStart) * (yEnd - yStart);
                r /= kPixel;
                g /= kPixel;
                b /= kPixel;

                int color = Color.rgb(r, g, b);
                imageMatrix[y * PIXEL_COUNT + x] = color;
            }
        }

        paintPanel.setMatrixColors(imageMatrix);
    }

    public void saveImage(OutputStream stream, int size) {
        Bitmap bitmap = MatrixConverter.createBitmapFromIntArray(paintPanel.getMatrixColors(), size);
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
        try {
            stream.close();
        } catch (IOException e) {
            Log.e("JavaIO", "Error while closing stream: " + e.getMessage());
        }
    }

    public void sendImage(String name) {
        byte[] nameBytes = name.getBytes(StandardCharsets.UTF_8);
        int len = nameBytes.length;

        byte[] matrix = MatrixConverter.convertMatrixToByteArray(paintPanel.getMatrixColors());

        byte[] data = new byte[2 + len + matrix.length];

        data[0] = (byte) ((len >> 8) & 0xFF);
        data[1] = (byte) (len & 0xFF);

        System.arraycopy(nameBytes, 0, data, 2, len);

        System.arraycopy(matrix, 0, data, 2 + len, matrix.length);

        tcpClientManager.sendBytes(1, data);
    }
}
