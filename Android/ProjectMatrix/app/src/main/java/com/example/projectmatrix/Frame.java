package com.example.projectmatrix;

import android.graphics.Bitmap;

public class Frame {
    public int[] pixels;
    public byte[] byteArray;
    public Bitmap bitmap;
    public int delay;

    public Frame(int[] pixels, byte[] byteArray, Bitmap bitmap, int delay) {
        this.pixels = pixels;
        this.bitmap = bitmap;
        this.byteArray = byteArray;
        this.delay = delay;
    }

    public Frame(int[] pixels, byte[] byteArray, Bitmap bitmap) {
        this.pixels = pixels;
        this.bitmap = bitmap;
        this.byteArray = byteArray;
        this.delay = -1;
    }
}
