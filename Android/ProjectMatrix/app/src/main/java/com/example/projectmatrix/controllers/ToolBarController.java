package com.example.projectmatrix.controllers;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.RadioButton;

import com.example.projectmatrix.views.PaintPanel;
import com.example.projectmatrix.R;
import com.example.projectmatrix.views.PixelEditor;

import java.util.HashMap;
import java.util.Map;

public class ToolBarController {
    public interface Actions {
        void onToolSelected(PixelEditor.PaintModes paintMode);
        void onUndo();
        void onRedo();
        void onClear(boolean send);
    }

    private final Activity activity;

    private final Map<PixelEditor.PaintModes, RadioButton> buttons;

    private ImageButton undoButton;
    private ImageButton redoButton;

    private final Actions callback;

    public ToolBarController(Activity activity, Actions callback) {
        this.activity = activity;
        this.callback = callback;

        buttons = new HashMap<>();

        addPaintButtons();
        addActionButtons();
    }

    private void addPaintButtons() {
        RadioButton pencilButton = activity.findViewById(R.id.pencilButton);
        buttons.put(PixelEditor.PaintModes.PENCIL, pencilButton);
        pencilButton.toggle();

        RadioButton eraserButton = activity.findViewById(R.id.eraserButton);
        buttons.put(PixelEditor.PaintModes.ERASER, eraserButton);

        RadioButton pipetteButton = activity.findViewById(R.id.pipetteButton);
        buttons.put(PixelEditor.PaintModes.PIPETTE, pipetteButton);

        RadioButton fillButton = activity.findViewById(R.id.fillButton);
        buttons.put(PixelEditor.PaintModes.FILL, fillButton);

        for (Map.Entry<PixelEditor.PaintModes, RadioButton> button : buttons.entrySet()) {
            button.getValue().setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    callback.onToolSelected(button.getKey());
                }
            });
        }

        Button clearButton = activity.findViewById(R.id.clearButton);
        clearButton.setOnClickListener(v -> callback.onClear(true));

        Button clearHereButton = activity.findViewById(R.id.clearHereButton);
        clearHereButton.setOnClickListener(v -> callback.onClear(false));
    }

    private void addActionButtons() {
        undoButton = activity.findViewById(R.id.undoButton);
        undoButton.setOnClickListener(v -> callback.onUndo());
        undoButton.setBackgroundTintList(ColorStateList.valueOf(Color.GRAY));

        redoButton = activity.findViewById(R.id.redoButton);
        redoButton.setOnClickListener(v -> callback.onRedo());
        redoButton.setBackgroundTintList(ColorStateList.valueOf(Color.GRAY));
    }

    public void render(boolean canUndo, boolean canRedo, PixelEditor.PaintModes paintMode) {
        undoButton.setBackgroundTintList(ColorStateList.valueOf(canUndo ? Color.GRAY : Color.BLACK));
        redoButton.setBackgroundTintList(ColorStateList.valueOf(canRedo ? Color.GRAY : Color.BLACK));

        if (buttons.containsKey(paintMode)) {
            RadioButton button = buttons.get(paintMode);
            if (button != null) {
                button.toggle();
            }
        }
    }
}
