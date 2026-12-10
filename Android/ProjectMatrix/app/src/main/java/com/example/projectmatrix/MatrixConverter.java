package com.example.projectmatrix;

import android.graphics.Bitmap;
import android.graphics.Color;

public class MatrixConverter {
    private static final int PIXEL_COUNT = 16;

    private static int gammaCorrection(int value, boolean inverse) {
        final double gamma = inverse ? (1.0 / 2.2) : 2.2;
        return (int) Math.round(255 * Math.pow(value / 255f, gamma));
    }

    public static byte[] convertMatrixToByteArray(int[] matrixColors) {
        byte[] data = new byte[matrixColors.length * 3];
        int i = 0;
        for (int color : matrixColors) {
            data[i++] = (byte) gammaCorrection(Color.red(color), false);
            data[i++] = (byte) gammaCorrection(Color.green(color), false);
            data[i++] = (byte) gammaCorrection(Color.blue(color), false);
        }
        return data;
    }

    public static int[] convertByteArrayToColors(byte[] data) {
        int length = data.length / 3;
        int[] colors = new int[length];
        for (int i = 0; i < length; i++) {
            int r = gammaCorrection(data[i * 3] & 0xFF, true);
            int g = gammaCorrection(data[i * 3 + 1] & 0xFF, true);
            int b = gammaCorrection(data[i * 3 + 2] & 0xFF, true);
            colors[i] = Color.rgb(r, g, b);
        }
        return colors;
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

    public static Bitmap createBitmapFromByteArray(byte[] data, int size) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);

        int[] pixels = new int[size * size];
        for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
                int x1 = x * PIXEL_COUNT / size;
                int y1 = y * PIXEL_COUNT / size;
                int i = (y1 * PIXEL_COUNT + x1) * 3;

                int r = gammaCorrection(data[i++] & 0xFF, true);
                int g = gammaCorrection(data[i++] & 0xFF, true);
                int b = gammaCorrection(data[i] & 0xFF, true);

                pixels[y * size + x] = Color.rgb(r, g, b);
            }
        }
        bitmap.setPixels(pixels, 0, size, 0, 0, size, size);

        return bitmap;
    }
}
