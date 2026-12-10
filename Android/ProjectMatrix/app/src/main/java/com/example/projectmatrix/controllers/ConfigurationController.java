package com.example.projectmatrix.controllers;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import androidx.annotation.RequiresPermission;

import com.example.projectmatrix.R;
import com.example.projectmatrix.network.BLEManager;

import java.util.function.Consumer;

public class ConfigurationController {
    private static final String TAG = "ConfigurationController";

    private boolean enabled;

    private final Activity activity;
    private final View mainView;

    private final TextView deviceText;

    private final TextView ssidHeaderText;
    private final EditText ssidEditText;
    private final TextView passwordHeaderText;
    private final EditText passwordEditText;
    private final Button sendConfigButton;

    private final PopupWindow popup;

    private String ssidSent;
    private String passwordSent;

    private Consumer<String> onIpChanged;

    private final SharedPreferences pref;

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    public ConfigurationController(Activity activity, BLEManager bleManager) {
        this.activity = activity;
        this.mainView = activity.findViewById(R.id.main);

        pref = activity.getSharedPreferences("wifi_config", Context.MODE_PRIVATE);
        String ssid = pref.getString("ssid", "");
        String password = pref.getString("password", "");

        View connectionView = activity.getLayoutInflater().inflate(R.layout.connection_layout, null);

        FrameLayout popupContainer = new FrameLayout(activity);

        popupContainer.setClickable(true);
        popupContainer.setBackgroundColor(0x66000000);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
        );

        popupContainer.addView(connectionView, params);

        popup = new PopupWindow(
                popupContainer,
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                true
        );

        popup.setOutsideTouchable(false);
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        deviceText = connectionView.findViewById(R.id.deviceText);

        ssidHeaderText = connectionView.findViewById(R.id.ssidHeaderText);
        ssidEditText = connectionView.findViewById(R.id.ssidEditText);
        passwordHeaderText = connectionView.findViewById(R.id.passwordHeaderText);
        passwordEditText = connectionView.findViewById(R.id.passwordEditText);
        sendConfigButton = connectionView.findViewById(R.id.sendConfigButton);

        mainView.post(() -> {
            ssidEditText.setText(ssid);
            passwordEditText.setText(password);
        });

        sendConfigButton.setOnClickListener(v -> {
            Log.d(TAG, "Enabled: " + enabled);
            if (!enabled) return;

            changeVisibility(false);

            ssidSent = ssidEditText.getText().toString();
            passwordSent = passwordEditText.getText().toString();
            Log.d(TAG, ssidSent + " " + passwordSent);
            bleManager.sendWifiConfig(ssidSent, passwordSent);
        });
    }

    public void changePopupVisibility(boolean visible, boolean settingsVisible) {
        mainView.post(() -> {
            changeVisibility(settingsVisible);

            if (visible && !popup.isShowing()) {
                popup.showAtLocation(mainView, Gravity.CENTER, 0, 0);
            } else if (!visible && popup.isShowing()) {
                popup.dismiss();
            }
        });
    }

    private void changeVisibility(boolean enabled) {
        this.enabled = enabled;

        activity.runOnUiThread(() -> {
            ssidHeaderText.setEnabled(enabled);
            ssidEditText.setEnabled(enabled);
            passwordHeaderText.setEnabled(enabled);
            passwordEditText.setEnabled(enabled);
            sendConfigButton.setEnabled(enabled);
        });
    }

    public void setDeviceName(String name) {
        activity.runOnUiThread(() -> {
            if (name == null || name.isBlank()) {
                deviceText.setText("No device found");
                changeVisibility(false);
            } else {
                deviceText.setText("Device found: " + name);
                changeVisibility(true);
            }
        });
    }

    public void setOnIpChanged(Consumer<String> onIpChanged) {
        this.onIpChanged = onIpChanged;
    }

    public void statusChanged(String status) {
        Log.d(TAG, "Status received: " + status);
        if (status.startsWith("CONNECTED")) {
            changePopupVisibility(false, false);

            String ip = status.substring(status.indexOf(":") + 1).trim();
            Log.d(TAG, "Local ip: " + ip);

            if (!ssidSent.isBlank() && !passwordSent.isBlank()) {
                pref.edit()
                        .putString("ssid", ssidSent)
                        .putString("password", passwordSent)
                        .apply();
            }
            ssidSent = null;
            passwordSent = null;

            if (onIpChanged != null) onIpChanged.accept(ip);
        } else if (status.startsWith("NOT_FOUND")) {
            activity.runOnUiThread(() -> {
                ColorStateList originalColor = ssidHeaderText.getTextColors();
                ssidHeaderText.setTextColor(ColorStateList.valueOf(Color.RED));
                new Handler(Looper.getMainLooper()).postDelayed(() ->
                        ssidHeaderText.setTextColor(originalColor), 1000);
            });
        }
    }

    public void deviceDisconnected() {
        Log.d(TAG, "Device disconnected");
        setDeviceName(null);
        changePopupVisibility(true, false);
    }
}
