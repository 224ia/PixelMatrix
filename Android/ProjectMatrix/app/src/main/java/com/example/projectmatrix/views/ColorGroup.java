package com.example.projectmatrix.views;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.RadioGroup;

public class ColorGroup extends RadioGroup {
    @FunctionalInterface
    public interface OnColorButtonCheckListener {
        void onButtonCheck(ColorButton button);
    }

    private OnColorButtonCheckListener listener;

    private ColorButton curColorButton;

    public ColorGroup(Context context) {
        super(context);
    }

    public ColorGroup(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();

        boolean first = true;
        int count = getChildCount();
        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            if (child instanceof ColorButton button) {
                button.setOnCheckedChangeListener(((buttonView, isChecked) -> {
                    if (isChecked) {
                        curColorButton = button;

                        if (listener != null) {
                            listener.onButtonCheck(button);
                        }
                    }
                }));
                if (first) {
                    button.toggle();
                    first = false;
                }
            }
        }
    }

    public void setOnColorButtonCheckListener(OnColorButtonCheckListener listener) {
        this.listener = listener;
    }

    public void setColor(int color) {
        if (curColorButton != null) {
            curColorButton.setColor(color);
        }
    }
}
