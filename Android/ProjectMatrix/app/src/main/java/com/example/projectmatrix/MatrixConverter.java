package com.example.projectmatrix;

import android.graphics.Bitmap;
import android.graphics.Color;

public class MatrixConverter {
    private static final int PIXEL_COUNT = 16;

    public static byte[] convertMatrixToByteArray(int[] matrixColors) {
        byte[] data = new byte[matrixColors.length * 3];
        int i = 0;
        for (int color : matrixColors) {
            data[i++] = (byte) (255 * Math.pow(Color.red(color) / 255f, 2.2));
            data[i++] = (byte) (255 * Math.pow(Color.green(color) / 255f, 2.2));
            data[i++] = (byte) (255 * Math.pow(Color.blue(color) / 255f, 2.2));
//            data[i++] = (byte) Color.red(color);
//            data[i++] = (byte) Color.green(color);
//            data[i++] = (byte) Color.blue(color);
        }
        return data;
    }

    public static Bitmap createBitmapFromIntArray(int[] matrixColors, int size) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);

        int[] pixels = new int[size * size];
        for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
                int x1 = x * PIXEL_COUNT / size;
                int y1 = y * PIXEL_COUNT / size;
                pixels[y * size + x] = matrixColors[y1 * PIXEL_COUNT + x1];
            }
        }
        bitmap.setPixels(pixels, 0, size, 0, 0, size, size);

        return bitmap;
    }
}
