package com.example.projectmatrix.main;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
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
import androidx.lifecycle.ViewModelProvider;

import com.example.projectmatrix.R;
import com.example.projectmatrix.records.RemoteFile;
import com.example.projectmatrix.controllers.AnimationController;
import com.example.projectmatrix.controllers.ColorPickerController;
import com.example.projectmatrix.controllers.ConfigurationController;
import com.example.projectmatrix.controllers.FileViewerController;
import com.example.projectmatrix.controllers.ImageController;
import com.example.projectmatrix.controllers.PaintSizeController;
import com.example.projectmatrix.controllers.ToolBarController;
import com.example.projectmatrix.network.BLEManager;
import com.example.projectmatrix.network.enums.ProtocolTypes;
import com.example.projectmatrix.network.TcpClientManager;
import com.example.projectmatrix.views.PaintPanel;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private final ActivityResultLauncher<String[]> permissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            isGranted -> {}
    );

    private EditorViewModel vm;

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

        vm = new ViewModelProvider(this).get(EditorViewModel.class);
        vm.setTcpClientManager(tcpClientManager);

        paintPanel = findViewById(R.id.paintPanel);

        initializeControllers();

        paintPanel.setPaintListener(new PaintPanel.PaintListener() {
            @Override public void onDown(int x, int y) { vm.down(x, y); }
            @Override public void onMove(int x, int y) { vm.move(x, y); }
            @Override public void onUp() { vm.up(); }
        });

        vm.getEditorState().observe(this, s -> {
            paintPanel.render(s);
            colorPickerController.render(s);
            toolBarController.render(s);
            animationController.render(s);
        });
        vm.getFilesState().observe(this, s -> fileViewerController.render(s));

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
                tcpClientManager.sendBytes(ProtocolTypes.BRIGHTNESS, data);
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
            vm.send(name);

            if (sendMenuPopup.isShowing()) {
                sendMenuPopup.dismiss();
            }
        });

        View.OnClickListener click = v -> {
            if (sendMenuPopup.isShowing()) {
                sendMenuPopup.dismiss();
            } else {
                nameEditText.setText(name);
                sendMenuPopup.showAtLocation(findViewById(R.id.main), Gravity.CENTER, 0, 0);
            }
        };
        findViewById(R.id.sendImageButton).setOnClickListener(click);
        findViewById(R.id.sendAnimationButton).setOnClickListener(click);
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
        colorPickerController = new ColorPickerController(this, color -> vm.setPaintColor(color));
        toolBarController = new ToolBarController(this, new ToolBarController.Actions() {
            @Override public void onToolSelected(PixelEditor.PaintModes paintMode) { vm.setPaintMode(paintMode); }
            @Override public void onUndo() { vm.undo(); }
            @Override public void onRedo() { vm.redo(); }
            @Override public void onClear(boolean send) { vm.clear(send); }
        });
        paintSizeController = new PaintSizeController(this, size -> vm.setPaintSize(size));
        imageController = new ImageController(this,
                pixels -> vm.setPixels(pixels, true),
                vm::getPixels);
        animationController = new AnimationController(this, new AnimationController.Animation() {
            @Override public void addFrame() { vm.addFrame(); }
            @Override public void onFrameSelected(int index) { vm.selectFrame(index); }
            @Override public void onDelayChanged(int index, int delay) { vm.changeFrameDelay(index, delay); }
            @Override public void onMove(int from, int to) { vm.moveFrame(from, to); }
        });
        configurationController = new ConfigurationController(this, bleManager);
        fileViewerController = new FileViewerController(this, new FileViewerController.Actions() {
            @Override public void onOpen() { vm.openFiles(); }
            @Override public void onClose() { vm.closeFiles(); }
            @Override public void onUse(RemoteFile remoteFile) { vm.useFile(remoteFile); }
            @Override public void onDelete(RemoteFile remoteFile) { vm.deleteFile(remoteFile); }
            @Override public void onLoad(RemoteFile remoteFile) { vm.loadFile(remoteFile); }
            @Override public void onPreviewRequested(RemoteFile remoteFile) { vm.previewFile(remoteFile); }
            @Override public void onPreviewClosed() { vm.closePreview(); }
        });
    }
}