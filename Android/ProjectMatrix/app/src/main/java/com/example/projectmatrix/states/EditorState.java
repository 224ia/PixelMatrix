package com.example.projectmatrix.states;

import com.example.projectmatrix.records.Frame;
import com.example.projectmatrix.main.PixelEditor;

import java.util.List;

public record EditorState(int[] pixels, int color, int brushSize, PixelEditor.PaintModes paintMode,
                          boolean canUndo, boolean canRedo, List<Frame> frames, int selectedIndex) {
}
