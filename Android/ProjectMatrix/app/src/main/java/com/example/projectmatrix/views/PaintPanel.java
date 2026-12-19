package com.example.projectmatrix.views;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.projectmatrix.ActionManager;

import java.util.Arrays;

public class PaintPanel extends View {
    public enum PaintModes {
        PENCIL, ERASER, PIPETTE, FILL
    }

    private PaintModes paintMode = PaintModes.PENCIL;

    @FunctionalInterface
    public interface OnAfterPipetteUseListener {
        void onUse(int color);
    }

    private OnAfterPipetteUseListener listener;

    @FunctionalInterface
    public interface OnMatrixChangedListener {
        void onMatrixChanged(int[] colors);
    }

    private OnMatrixChangedListener matrixChangeListener;

    private Paint paint;

    private final int PIXEL_COUNT = 16;
    private float width;
    private float height;

    private int paintColor = Color.WHITE;
    private final int eraserColor = Color.BLACK;

    private int paintSize = 1;

    private int[] matrixColors;

    private boolean isDown;
    private int[] matrixBeforePaint;

    private int prevX;
    private int prevY;

    private ActionManager actionManager;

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
        paint = new Paint();

        matrixColors = new int[PIXEL_COUNT * PIXEL_COUNT];
        Arrays.fill(matrixColors, Color.BLACK);
    }

    public void setOnActionStackChanged(ActionManager.OnStackChangedListener listener) {
        actionManager = new ActionManager(listener);

        actionManager.setOnExecuteOrUndoListener((action, execute) -> {
            matrixColors = execute ? action.newMatrix().clone() : action.prevMatrix().clone();
            drawUpdate(action.updateDevice());
        });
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
                int color = matrixColors[y * PIXEL_COUNT + x];
                paint.setColor(color);
                canvas.drawRect(x * width, y * height, (x + 1) * width, (y + 1) * height, paint);
            }
        }
    }

    private void pipetteUse(float touchX, float touchY) {
        int x = (int) Math.floor(touchX / width);
        int y = (int) Math.floor(touchY / height);

        if (x < 0 || x >= PIXEL_COUNT || y < 0 || y >= PIXEL_COUNT) return;

        int color = matrixColors[y * PIXEL_COUNT + x];
        if (listener != null) {
            listener.onUse(color);
        }
        paintColor = color;
    }

    private void spreadFill(int x, int y, boolean[] visited, int colorToChange) {
        for (int x1 = x - 1; x1 <= x + 1; x1 += 2) {
            if (x1 < 0 || x1 >= PIXEL_COUNT) continue;

            int ind = y * PIXEL_COUNT + x1;
            if (matrixColors[ind] != colorToChange) continue;

            if (visited[ind]) continue;

            visited[ind] = true;
            spreadFill(x1, y, visited, colorToChange);
        }
        for (int y1 = y - 1; y1 <= y + 1; y1 += 2) {
            if (y1 < 0 || y1 >= PIXEL_COUNT) continue;

            int ind = y1 * PIXEL_COUNT + x;
            if (matrixColors[ind] != colorToChange) continue;

            if (visited[ind]) continue;

            visited[ind] = true;
            spreadFill(x, y1, visited, colorToChange);
        }
    }

    private void fillUse(float touchX, float touchY) {
        int x = (int) Math.floor(touchX / width);
        int y = (int) Math.floor(touchY / height);

        if (x < 0 || x >= PIXEL_COUNT || y < 0 || y >= PIXEL_COUNT) return;

        int ind = y * PIXEL_COUNT + x;
        int colorToChange = matrixColors[ind];
        if (colorToChange == paintColor) return;

        boolean[] visited = new boolean[PIXEL_COUNT * PIXEL_COUNT];
        visited[ind] = true;

        spreadFill(x, y, visited, colorToChange);

        int[] newMatrix = new int[PIXEL_COUNT * PIXEL_COUNT];
        for (int i = 0; i < PIXEL_COUNT * PIXEL_COUNT; i++) {
            newMatrix[i] = visited[i] ? paintColor : matrixColors[i];
        }

        actionManager.execute(matrixColors, newMatrix);
    }

    private void paintPixel(float touchX, float touchY) {
        if (!isDown) return;

        int x = (int) Math.floor(touchX / width);
        int y = (int) Math.floor(touchY / height);

        if (x == prevX && y ==  prevY) return;
        if (x < 0 || x >= PIXEL_COUNT || y < 0 || y >= PIXEL_COUNT) return;

        prevX = x;
        prevY = y;

        for (int x1 = Math.max(0, x - paintSize + 1); x1 < Math.min(PIXEL_COUNT, x + paintSize); x1++) {
            for (int y1 = Math.max(0, y - paintSize + 1); y1 < Math.min(PIXEL_COUNT, y + paintSize); y1++) {
                matrixColors[y1 * PIXEL_COUNT + x1] = paintMode == PaintModes.PENCIL ? paintColor : eraserColor;
            }
        }

        drawUpdate(true);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                switch (paintMode) {
                    case PIPETTE -> pipetteUse(event.getX(), event.getY());
                    case FILL -> fillUse(event.getX(), event.getY());
                    default -> {
                        isDown = true;
                        matrixBeforePaint = matrixColors.clone();
                        prevX = -1;
                        prevY = -1;
                        paintPixel(event.getX(), event.getY());
                    }
                }
                break;
            case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL:
                if (isDown) {
                    isDown = false;

                    if (!Arrays.equals(matrixBeforePaint, matrixColors)) {
                        actionManager.execute(matrixBeforePaint, matrixColors);
                    }

                    matrixBeforePaint = null;
                }
                break;
            case MotionEvent.ACTION_MOVE:
                paintPixel(event.getX(), event.getY());
                break;
        }

        return true;
    }

    public void clear(boolean updateDevice) {
        int[] empty = new int[matrixColors.length];
        Arrays.fill(empty, Color.BLACK);
        actionManager.execute(matrixColors, empty, updateDevice);
    }

    private void drawUpdate(boolean updateDevice) {
        if (updateDevice && matrixChangeListener != null) {
            matrixChangeListener.onMatrixChanged(matrixColors.clone());
        }

        invalidate();
    }

    public int[] getMatrixColors() {
        return matrixColors.clone();
    }

    public void setMatrixColors(int[] matrixColors) {
        if (matrixColors.length != this.matrixColors.length) return;

        actionManager.execute(this.matrixColors, matrixColors);
    }
    public void setMatrixColorsWithoutDrawing(int[] matrixColors) {
        if (matrixColors.length != this.matrixColors.length) return;

        actionManager.execute(this.matrixColors, matrixColors, false);
    }

    public void setPaintColor(int color) {
        paintColor = color;
    }

    public void setPaintSize(int size) {
        paintSize = size;
    }

    public void setPaintMode(PaintModes paintMode) {
        this.paintMode = paintMode;
    }

    public void setOnAfterPipetteUse(OnAfterPipetteUseListener listener) {
        this.listener = listener;
    }

    public void setOnMatrixChanged(OnMatrixChangedListener listener) {
        matrixChangeListener = listener;
    }

    public void undo() {
        actionManager.undo();
    }

    public void redo() {
        actionManager.redo();
    }
}
