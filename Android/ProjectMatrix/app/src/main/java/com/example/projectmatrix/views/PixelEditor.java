package com.example.projectmatrix.views;

import android.graphics.Color;

import com.example.projectmatrix.ActionManager;

import java.util.Arrays;

public class PixelEditor {
    public static final int SIZE = 16;


    public enum PaintModes {
        PENCIL, ERASER, PIPETTE, FILL
    }

    private PaintModes paintMode = PaintModes.PENCIL;


    private int paintColor = Color.WHITE;
    private final int eraserColor = Color.BLACK;

    private int paintSize = 1;
    private boolean isDown;

    private int[] matrixColors;
    private int[] matrixBeforePaint;
    private ActionManager actionManager;
    private boolean actionSendUpdate;

    public PixelEditor() {
        Arrays.fill(matrixColors, Color.BLACK);
        actionManager.setOnExecuteOrUndoListener((action, execute) -> {
            matrixColors = execute ? action.newMatrix().clone() : action.prevMatrix().clone();
            actionSendUpdate = action.updateDevice();
        });
    }

    private void spreadFill(int x, int y, boolean[] visited, int colorToChange) {
        for (int x1 = x - 1; x1 <= x + 1; x1 += 2) {
            if (x1 < 0 || x1 >= SIZE) continue;

            int ind = y * SIZE + x1;
            if (matrixColors[ind] != colorToChange) continue;

            if (visited[ind]) continue;

            visited[ind] = true;
            spreadFill(x1, y, visited, colorToChange);
        }
        for (int y1 = y - 1; y1 <= y + 1; y1 += 2) {
            if (y1 < 0 || y1 >= SIZE) continue;

            int ind = y1 * SIZE + x;
            if (matrixColors[ind] != colorToChange) continue;

            if (visited[ind]) continue;

            visited[ind] = true;
            spreadFill(x, y1, visited, colorToChange);
        }
    }

    private void fillUse(int x, int y) {
        int ind = y * SIZE + x;
        int colorToChange = matrixColors[ind];
        if (colorToChange == paintColor) return;

        boolean[] visited = new boolean[SIZE * SIZE];
        visited[ind] = true;

        spreadFill(x, y, visited, colorToChange);

        int[] newMatrix = new int[SIZE * SIZE];
        for (int i = 0; i < SIZE * SIZE; i++) {
            newMatrix[i] = visited[i] ? paintColor : matrixColors[i];
        }

        actionManager.execute(matrixColors, newMatrix);
    }

    public void setOnActionStackChanged(ActionManager.OnStackChangedListener listener) {
        actionManager = new ActionManager(listener);


    }

    private boolean paintPixel(int x, int y) {
        int color = paintMode == PaintModes.PENCIL ? paintColor : eraserColor;
        for (int x1 = Math.max(0, x - paintSize + 1); x1 < Math.min(SIZE, x + paintSize); x1++) {
            for (int y1 = Math.max(0, y - paintSize + 1); y1 < Math.min(SIZE, y + paintSize); y1++) {
                matrixBeforePaint[y1 * SIZE + x1] = color;
            }
        }
        return true;
    }

    public boolean clear(boolean updateDevice) {
        int[] empty = new int[matrixColors.length];
        Arrays.fill(empty, Color.BLACK);
        actionManager.execute(matrixColors, empty, updateDevice);
        return updateDevice;
    }

    private boolean inBounds(int x, int y) {
        return (x >= 0 && x < SIZE) && (y >= 0 && y < SIZE);
    }

    public boolean down(int x, int y) {
        if (!inBounds(x, y)) return false;
        switch (paintMode) {
            case PIPETTE -> paintColor = matrixColors[y * SIZE + x];
            case FILL -> fillUse(x, y);
            default -> {
                isDown = true;
                matrixBeforePaint = matrixColors.clone();
                paintPixel(x, y);
            }
        }
        return true;
    }

    public boolean move(int x, int y) {
        if (!isDown) return false;
        if (!inBounds(x, y)) return false;
        return paintPixel(x, y);
    }

    public boolean up() {
        if (!isDown) return false;
        isDown = false;

        boolean changed = !Arrays.equals(matrixBeforePaint, matrixColors);
        if (changed) actionManager.execute(matrixBeforePaint, matrixColors);
        matrixBeforePaint = null;

        return changed;
    }

    public int[] getPixels() {
        return matrixColors;
    }
    public PaintModes getPaintMode() {
        return paintMode;
    }
    public int getPaintColor() {
        return paintColor;
    }
    public int getPaintSize() {
        return paintSize;
    }
    public boolean canUndo() {
        return actionManager.canUndo();
    }
    public boolean canRedo() {
        return actionManager.canRedo();
    }

    public boolean setPixels(int[] pixels, boolean send) {
        matrixColors = pixels;
        return send;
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

    public boolean undo() {
        actionSendUpdate = false;
        actionManager.undo();
        return actionSendUpdate;
    }

    public boolean redo() {
        actionSendUpdate = false;
        actionManager.redo();
        return actionSendUpdate;
    }
}
