package com.example.projectmatrix;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.PopupWindow;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.RequiresApi;
import androidx.annotation.RequiresPermission;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatEditText;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.projectmatrix.controllers.AnimationController;
import com.example.projectmatrix.controllers.ColorPickerController;
import com.example.projectmatrix.controllers.ConfigurationController;
import com.example.projectmatrix.controllers.FileViewerController;
import com.example.projectmatrix.controllers.ImageController;
import com.example.projectmatrix.controllers.PaintSizeController;
import com.example.projectmatrix.controllers.ToolBarController;
import com.example.projectmatrix.network.BLEManager;
import com.example.projectmatrix.network.TcpClientManager;
import com.example.projectmatrix.views.PaintPanel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private final ActivityResultLauncher<String[]> permissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            isGranted -> {}
    );

    private TcpClientManager tcpClientManager;
    private BLEManager bleManager;

    private PaintPanel paintPanel;

    private ColorPickerController colorPickerController;
    private ToolBarController toolBarController;
    private PaintSizeController paintSizeController;
    private ImageController imageController;
    private AnimationController animationController;
    private ConfigurationController configurationController;
    private FileViewerController fileViewerController;

    private String name = "";
    private boolean isImage;
    private boolean isAnim;


    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    @RequiresApi(api = Build.VERSION_CODES.S)
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        gainPermissions();
        initializeNetwork();

        paintPanel = findViewById(R.id.paintPanel);
        paintPanel.setOnMatrixChanged(colors ->
                tcpClientManager.sendBytes(0, MatrixConverter.convertMatrixToByteArray(colors)));

        initializeControllers();

        paintPanel.setOnAfterPipetteUse(color -> {
            colorPickerController.setColor(color);
            toolBarController.toggleButton(PaintPanel.PaintModes.PENCIL);
        });

        bleManager.setOnDeviceFound(s -> configurationController.setDeviceName(s));

        configurationController.setOnIpChanged(s -> tcpClientManager.changeHostIp(s));
        bleManager.setOnStatusChanged(s -> configurationController.statusChanged(s));
        bleManager.setOnDeviceDisconnected(() -> {
            configurationController.deviceDisconnected();
            tcpClientManager.closeQuietly();
            bleManager.startScan();
        });

        configurationController.changePopupVisibility(true, false);

        SeekBar brightnessSlider = findViewById(R.id.brightnessSlider);
        TextView brightnessValueText = findViewById(R.id.brightnessValueText);
        brightnessSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                brightnessValueText.setText(String.valueOf(progress));

                byte[] data = {(byte) progress};
                tcpClientManager.sendBytes(3, data);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {

            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {

            }
        });
        brightnessSlider.setProgress(50);

        View sendMenuView = getLayoutInflater().inflate(R.layout.send_image_menu, null);

        AppCompatEditText nameEditText = sendMenuView.findViewById(R.id.nameEditText);
        nameEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                if (s.length() == 0) return;
                if (name.equals(s.toString())) return;
                name = s.toString();
            }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

            }
        });
        Button sendButton = sendMenuView.findViewById(R.id.sendButton);

        PopupWindow sendMenuPopup = new PopupWindow(
                sendMenuView,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                true
        );

        sendButton.setOnClickListener(v -> {
            if (isImage) {
                imageController.sendImage(name);
            } else if (isAnim) {
                animationController.sendAnimation(name);
            }

            if (sendMenuPopup.isShowing()) {
                sendMenuPopup.dismiss();
            }
        });

        sendMenuPopup.setOnDismissListener(() -> {
            isImage = false;
            isAnim = false;
        });

        imageController.setButtonListener(v -> {
            if (sendMenuPopup.isShowing()) {
                sendMenuPopup.dismiss();
            } else {
                nameEditText.setText(name);
                sendMenuPopup.showAtLocation(findViewById(R.id.main), Gravity.CENTER, 0, 0);
                isImage = true;
                isAnim = false;
            }
        });

        animationController.setButtonListener(v -> {
            if (sendMenuPopup.isShowing()) {
                sendMenuPopup.dismiss();
            } else {
                nameEditText.setText(name);
                sendMenuPopup.showAtLocation(findViewById(R.id.main), Gravity.CENTER, 0, 0);
                isImage = false;
                isAnim = true;
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        bleManager.startScan();
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_SCAN)
    @Override
    protected void onPause() {
        super.onPause();

        bleManager.stopScan();
    }

    @RequiresApi(api = Build.VERSION_CODES.S)
    private void gainPermissions() {
        List<String> permissionsMissing = new ArrayList<>(2);
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN)
                != PackageManager.PERMISSION_GRANTED) {
            Log.d("PermissionMissing", "Scan");
            permissionsMissing.add(Manifest.permission.BLUETOOTH_SCAN);
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
                != PackageManager.PERMISSION_GRANTED) {
            Log.d("PermissionMissing", "Connect");
            permissionsMissing.add(Manifest.permission.BLUETOOTH_CONNECT);
        }
        permissionLauncher.launch(permissionsMissing.toArray(new String[0]));
    }

    private void initializeNetwork() {
        tcpClientManager = new TcpClientManager("192.168.50.30", 5000);
        bleManager = new BLEManager(this);
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    private void initializeControllers() {
        colorPickerController = new ColorPickerController(this, paintPanel);
        toolBarController = new ToolBarController(this, paintPanel);
        paintSizeController = new PaintSizeController(this, paintPanel);
        imageController = new ImageController(this, paintPanel, tcpClientManager);
        animationController = new AnimationController(this, paintPanel, tcpClientManager);
        configurationController = new ConfigurationController(this, bleManager);
        fileViewerController = new FileViewerController(this, tcpClientManager, animationController, paintPanel);
    }
}