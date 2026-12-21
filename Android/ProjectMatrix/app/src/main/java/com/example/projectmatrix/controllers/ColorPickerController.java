package com.example.projectmatrix.controllers;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.PopupWindow;

import com.example.projectmatrix.states.EditorState;
import com.example.projectmatrix.views.ColorGroup;
import com.example.projectmatrix.R;
import com.skydoves.colorpickerview.ColorPickerView;
import com.skydoves.colorpickerview.listeners.ColorListener;
import com.skydoves.colorpickerview.sliders.BrightnessSlideBar;

import java.util.function.Consumer;

public class ColorPickerController {
    private final ColorPickerView colorWheel;
    private final ColorGroup colorGroup;
    private final ImageButton colorButton;
    private final EditText redValueEditText;
    private final EditText greenValueEditText;
    private final EditText blueValueEditText;

    private final Consumer<Integer> setPaintColor;

    public ColorPickerController(Activity activity, Consumer<Integer> callback) {
        this.setPaintColor = callback;

        colorButton = activity.findViewById(R.id.colorButton);
        View popupView = activity.getLayoutInflater().inflate(R.layout.color_popup_layout, null);

        colorWheel = popupView.findViewById(R.id.colorPickerView);
        colorGroup = popupView.findViewById(R.id.colorGroup);

        redValueEditText = popupView.findViewById(R.id.redValueEditText);
        greenValueEditText = popupView.findViewById(R.id.greenValueEditText);
        blueValueEditText = popupView.findViewById(R.id.blueValueEditText);

        colorGroup.setOnColorButtonCheckListener(button -> {
            int color = button.getColor();

            colorButton.setBackgroundTintList(ColorStateList.valueOf(color));

            try {
                colorWheel.selectByHsvColor(color);
            } catch (IllegalAccessException ignored) {}

            redValueEditText.setText(String.valueOf(Color.red(color)));
            greenValueEditText.setText(String.valueOf(Color.green(color)));
            blueValueEditText.setText(String.valueOf(Color.blue(color)));

            setPaintColor.accept(color);
        });

        colorWheel.setColorListener((ColorListener) (color, fromUser) -> {
            if (!fromUser) return;

            colorGroup.setColor(color);
            colorButton.setBackgroundTintList(ColorStateList.valueOf(color));

            redValueEditText.setText(String.valueOf(Color.red(color)));
            greenValueEditText.setText(String.valueOf(Color.green(color)));
            blueValueEditText.setText(String.valueOf(Color.blue(color)));

            setPaintColor.accept(color);
        });
        BrightnessSlideBar brightnessSlideBar = popupView.findViewById(R.id.brightnessSlider);
        colorWheel.attachBrightnessSlider(brightnessSlideBar);

        redValueEditText.addTextChangedListener(createColorValueTextWatcher());
        greenValueEditText.addTextChangedListener(createColorValueTextWatcher());
        blueValueEditText.addTextChangedListener(createColorValueTextWatcher());

        PopupWindow popup = new PopupWindow(
                popupView,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                true
        );
        colorButton.setOnClickListener(v -> {
            if (popup.isShowing()) {
                popup.dismiss();
            } else {
                int xOff = (int) (80 * activity.getResources().getDisplayMetrics().density);
                popup.showAsDropDown(colorButton, -xOff, 0);
            }
        });
    }

    private TextWatcher createColorValueTextWatcher() {
        return new TextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                if (s.length() == 0) return;

                int r = Math.clamp(Integer.parseInt(redValueEditText.getText().toString()), 0, 255);
                int g = Math.clamp(Integer.parseInt(greenValueEditText.getText().toString()), 0, 255);
                int b = Math.clamp(Integer.parseInt(blueValueEditText.getText().toString()), 0, 255);
                int color = Color.rgb(r, g, b);

                colorButton.setBackgroundTintList(ColorStateList.valueOf(color));

                colorGroup.setColor(color);
                try {
                    colorWheel.selectByHsvColor(color);
                } catch (IllegalAccessException ignored) {}

                setPaintColor.accept(color);
            }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

            }
        };
    }

    public void render(EditorState s) {
        int color = s.color();

        colorButton.setBackgroundTintList(ColorStateList.valueOf(color));

        colorGroup.setColor(color);
        try {
            colorWheel.selectByHsvColor(color);
        } catch (IllegalAccessException ignored) {}

        redValueEditText.setText(String.valueOf(Color.red(color)));
        greenValueEditText.setText(String.valueOf(Color.green(color)));
        blueValueEditText.setText(String.valueOf(Color.blue(color)));
    }
}
