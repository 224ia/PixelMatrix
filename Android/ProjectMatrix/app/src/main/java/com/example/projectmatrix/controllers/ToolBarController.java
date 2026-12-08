package com.example.projectmatrix.controllers;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.RadioButton;

import com.example.projectmatrix.views.PaintPanel;
import com.example.projectmatrix.R;

import java.util.HashMap;
import java.util.Map;

public class ToolBarController {
    private final Activity activity;
    private final PaintPanel paintPanel;

    private final Map<PaintPanel.PaintModes, RadioButton> buttons;

    public ToolBarController(Activity activity, PaintPanel paintPanel) {
        this.activity = activity;
        this.paintPanel = paintPanel;

        buttons = new HashMap<>();

        addPaintButtons();
        addActionButtons();
    }

    private void addPaintButtons() {
        RadioButton pencilButton = activity.findViewById(R.id.pencilButton);
        buttons.put(PaintPanel.PaintModes.PENCIL, pencilButton);
        pencilButton.toggle();

        RadioButton eraserButton = activity.findViewById(R.id.eraserButton);
        buttons.put(PaintPanel.PaintModes.ERASER, eraserButton);

        RadioButton pipetteButton = activity.findViewById(R.id.pipetteButton);
        buttons.put(PaintPanel.PaintModes.PIPETTE, pipetteButton);

        RadioButton fillButton = activity.findViewById(R.id.fillButton);
        buttons.put(PaintPanel.PaintModes.FILL, fillButton);

        for (Map.Entry<PaintPanel.PaintModes, RadioButton> button : buttons.entrySet()) {
            button.getValue().setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    paintPanel.setPaintMode(button.getKey());
                }
            });
        }

        Button clearButton = activity.findViewById(R.id.clearButton);
        clearButton.setOnClickListener(v -> paintPanel.clear(true));

        Button clearHereButton = activity.findViewById(R.id.clearHereButton);
        clearHereButton.setOnClickListener(v -> paintPanel.clear(false));
    }

    private void addActionButtons() {
        ImageButton undoButton = activity.findViewById(R.id.undoButton);
        undoButton.setOnClickListener(v -> paintPanel.undo());
        undoButton.setBackgroundTintList(ColorStateList.valueOf(Color.GRAY));

        ImageButton redoButton = activity.findViewById(R.id.redoButton);
        redoButton.setOnClickListener(v -> paintPanel.redo());
        redoButton.setBackgroundTintList(ColorStateList.valueOf(Color.GRAY));

        paintPanel.setOnActionStackChanged((undoStackEmpty, redoStackEmpty) -> {
            undoButton.setBackgroundTintList(ColorStateList.valueOf(undoStackEmpty ? Color.GRAY : Color.BLACK));
            redoButton.setBackgroundTintList(ColorStateList.valueOf(redoStackEmpty ? Color.GRAY : Color.BLACK));
        });
    }

    public void toggleButton(PaintPanel.PaintModes paintMode) {
        if (buttons.containsKey(paintMode)) {
            RadioButton button = buttons.get(paintMode);
            if (button != null) {
                button.toggle();
            }
        }
    }
}
