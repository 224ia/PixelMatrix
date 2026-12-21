package com.example.projectmatrix.controllers;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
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

import com.example.projectmatrix.util.MatrixConverter;
import com.example.projectmatrix.R;
import com.example.projectmatrix.main.PixelEditor;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class ImageController {
    private final ComponentActivity activity;

    private final Consumer<int[]> onImageLoaded;
    private final Supplier<int[]> pixelsSource;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final ActivityResultLauncher<Intent> fileChooserLauncher;
    private final ActivityResultLauncher<String> createFileLauncher;

    private int size = PixelEditor.SIZE;

    public ImageController(ComponentActivity activity, Consumer<int[]> onImageLoaded, Supplier<int[]> pixelsSource) {
        this.activity = activity;
        this.onImageLoaded = onImageLoaded;
        this.pixelsSource = pixelsSource;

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
                bitmap = ImageDecoder.decodeBitmap(source, (decoder, info, src) ->
                        decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE));
            } else {
                try (InputStream inputStream = activity.getContentResolver().openInputStream(uri)) {
                    bitmap = BitmapFactory.decodeStream(inputStream);
                }
            }

            int[] matrix = MatrixConverter.bitmapToMatrix(bitmap, PixelEditor.SIZE);
            activity.runOnUiThread(() -> onImageLoaded.accept(matrix));
        } catch (Exception e) {
            Log.e("SelectFile", e.toString());
        }
    }

    public void saveImage(OutputStream stream, int size) {
        Bitmap bitmap = MatrixConverter.createBitmapFromIntArray(pixelsSource.get(), size);
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
        try {
            stream.close();
        } catch (IOException e) {
            Log.e("JavaIO", "Error while closing stream: " + e.getMessage());
        }
    }
}
