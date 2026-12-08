package com.example.projectmatrix.views;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.util.AttributeSet;

import com.example.projectmatrix.R;

import org.jspecify.annotations.Nullable;

public class ColorButton extends androidx.appcompat.widget.AppCompatRadioButton {
    private GradientDrawable shape;

    private int color = Color.WHITE;

    public ColorButton(Context context) {
        super(context);
        init();
    }

    public ColorButton(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public ColorButton(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        LayerDrawable background = (LayerDrawable) getBackground();
        shape = (GradientDrawable) background.findDrawableByLayerId(R.id.shape);
    }

    public int getColor() {
        return color;
    }

    public void setColor(int color) {
        this.color = color;
        shape.setColor(color);
    }
}
