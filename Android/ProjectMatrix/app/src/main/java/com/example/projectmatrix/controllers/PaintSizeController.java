package com.example.projectmatrix.controllers;

import android.app.Activity;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.PopupWindow;
import android.widget.SeekBar;

import com.example.projectmatrix.views.PaintPanel;
import com.example.projectmatrix.R;

import java.util.function.Consumer;

public class PaintSizeController {
    public PaintSizeController(Activity activity, Consumer<Integer> callback) {
        View sizePopupView = activity.getLayoutInflater().inflate(R.layout.size_poput_layout, null);

        SeekBar sizeSlider = sizePopupView.findViewById(R.id.sizeSlider);
        EditText sizeValueText = sizePopupView.findViewById(R.id.sizeValueText);
        Button sizeButton = activity.findViewById(R.id.sizeButton);

        PopupWindow sizePopup = new PopupWindow(
                sizePopupView,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                true
        );

        sizeButton.setOnClickListener(v -> {
            if (sizePopup.isShowing()) {
                sizePopup.dismiss();
            } else {
                sizePopup.showAsDropDown(sizeButton);
            }
        });

        sizeSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) return;
                callback.accept(progress + 1);
                sizeValueText.setText(String.valueOf(progress + 1));
                sizeButton.setText(progress + 1 + "px");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {

            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {

            }
        });
        sizeSlider.setProgress(1);

        sizeValueText.addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                if (s.length() == 0) return;
                int value = Integer.parseInt(s.toString());
                callback.accept(value);
                sizeSlider.setProgress(value - 1);
                sizeButton.setText(value + "px");
            }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

            }
        });
        sizeValueText.setText("1");
    }
}
