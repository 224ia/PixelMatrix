package com.example.projectmatrix.controllers;

import com.example.projectmatrix.Frame;
import com.example.projectmatrix.views.PixelEditor;

import java.util.List;

public record EditorState(int[] pixels, int color, int brushSize, PixelEditor.PaintModes paintMode,
                          boolean canUndo, boolean canRedo, List<Frame> frames, int selectedIndex) {
}
