package com.example.projectmatrix.views;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.projectmatrix.states.EditorState;
import com.example.projectmatrix.main.PixelEditor;

import java.util.Arrays;

public class PaintPanel extends View {
    public interface PaintListener {
        void onDown(int x, int y);
        void onMove(int x, int y);
        void onUp();
    }

    private final int PIXEL_COUNT = PixelEditor.SIZE;

    private float width;
    private float height;

    private int[] matrixColors = new int[PIXEL_COUNT * PIXEL_COUNT];
    private final Paint paint = new Paint();

    private PaintListener listener;

    private int prevX;
    private int prevY;


    public PaintPanel(Context context) {
        super(context);
        init();
    }

    public PaintPanel(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public PaintPanel(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    public PaintPanel(Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        init();
    }

    private void init() {
        Arrays.fill(matrixColors, Color.BLACK);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);

        width = (float) w / PIXEL_COUNT;
        height = (float) h / PIXEL_COUNT;
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);

        for (int y = 0; y < PIXEL_COUNT; y++) {
            for (int x = 0; x < PIXEL_COUNT; x++) {
                paint.setColor(matrixColors[y * PIXEL_COUNT + x]);
                canvas.drawRect(x * width, y * height, (x + 1) * width, (y + 1) * height, paint);
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (listener == null) return true;
        int x = (int) Math.floor(event.getX() / width);
        int y = (int) Math.floor(event.getY() / height);
        boolean inside = x >= 0 && x < PIXEL_COUNT && y >= 0 && y < PIXEL_COUNT;

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                prevX = prevY = -1;
                if (inside) {
                    prevX = x;
                    prevY = y;
                    listener.onDown(x, y);
                }
                break;
            case MotionEvent.ACTION_MOVE:
                if (!inside || (prevX == x && prevY == y)) break;
                prevX = x;
                prevY = y;
                listener.onMove(x, y);
                break;
            case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL:
                listener.onUp();
                break;
        }

        return true;
    }

    public void render(EditorState s) {
        int[] pixels = s.pixels();
        if (pixels.length != this.matrixColors.length) return;
        this.matrixColors = pixels;
        invalidate();
    }

    public void setPaintListener(PaintListener listener) {
        this.listener = listener;
    }
}
