package com.example.projectmatrix.network;

import static android.content.Context.BLUETOOTH_SERVICE;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresPermission;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.function.Consumer;

public class BLEManager {
    private static final String TAG = "BLEManager";

    private final Activity activity;

    private final BluetoothLeScanner scanner;
    private BluetoothGatt gatt;

    private BluetoothGattCharacteristic configCharacteristic;
    private BluetoothGattCharacteristic statusCharacteristic;

    private static final String DEVICE_NAME = "PixelMatrix";

    private static final UUID SERVICE_UUID = UUID.fromString("12345678-1234-1234-1234-123456789000");
    private static final UUID CONFIG_UUID = UUID.fromString("12345678-1234-1234-1234-123456789001");
    private static final UUID STATUS_UUID = UUID.fromString("12345678-1234-1234-1234-123456789002");
    private static final UUID CCCD_UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");

    private Consumer<String> onDeviceFound;
    private Consumer<String> onStatusChanged;

    private Runnable onDeviceDisconnected;

    public void setOnDeviceFound(Consumer<String> onDeviceFound) {
        this.onDeviceFound = onDeviceFound;
    }

    public void setOnStatusChanged(Consumer<String> onStatusChanged) {
        this.onStatusChanged = onStatusChanged;
    }

    public void setOnDeviceDisconnected(Runnable onDeviceDisconnected) {
        this.onDeviceDisconnected = onDeviceDisconnected;
    }

    public BLEManager(Activity activity) {
        this.activity = activity;

        BluetoothManager manager = (BluetoothManager) activity.getSystemService(BLUETOOTH_SERVICE);

        BluetoothAdapter adapter = manager.getAdapter();
        scanner = adapter.getBluetoothLeScanner();
    }

    public void startScan() {
        if (gatt != null) {
            Log.d(TAG, "Device is already found");
            return;
        }
        scanner.startScan(scanCallback);
        Log.d(TAG, "Scan started");
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_SCAN)
    public void stopScan() {
        scanner.stopScan(scanCallback);
        Log.d(TAG, "Scan stopped");
    }

    private final ScanCallback scanCallback = new ScanCallback() {
        @RequiresPermission(allOf = {Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN})
        @Override
        public void onScanResult(int callbackType, ScanResult result) {
            BluetoothDevice device = result.getDevice();

            Log.d(TAG, "Device found: " + device.getName());
            if (gatt != null) return;

            if (DEVICE_NAME.equals(device.getName())) {
                scanner.stopScan(this);

                gatt = device.connectGatt(activity, false, gattCallback);
            }
        }

        @Override
        public void onScanFailed(int errorCode) {
            Log.d(TAG, "Failed: " + errorCode);
        }
    };

    private final BluetoothGattCallback gattCallback = new BluetoothGattCallback() {
        @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        @Override
        public void onConnectionStateChange(BluetoothGatt newGatt, int status, int newState) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    Log.e(TAG, "Connection error: " + status);
                    return;
                }

                newGatt.requestMtu(100);
                newGatt.discoverServices();

            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                Log.d(TAG, "Bluetooth device disconnected. Status: " + status);

                gatt = null;
                configCharacteristic = null;
                statusCharacteristic = null;

                if (onDeviceDisconnected != null) onDeviceDisconnected.run();
            }
        }

        @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        @Override
        public void onMtuChanged(BluetoothGatt gatt, int mtu, int status) {
            Log.d(TAG, "Negotiated MTU: " + mtu);

            if (status != BluetoothGatt.GATT_SUCCESS) {
                Log.w(TAG, "MTU negotiation failed");
            }

            gatt.discoverServices();
        }

        @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        @Override
        public void onServicesDiscovered(BluetoothGatt gatt, int status) {
            if (status != BluetoothGatt.GATT_SUCCESS) return;

            BluetoothGattService service = gatt.getService(SERVICE_UUID);
            Log.d(TAG, "Service found");

            if (service == null) return;

            configCharacteristic = service.getCharacteristic(CONFIG_UUID);
            statusCharacteristic = service.getCharacteristic(STATUS_UUID);

            enableNotifications(gatt);

            if (onDeviceFound != null) onDeviceFound.accept(gatt.getDevice().getName());
        }

        @Override
        public void onCharacteristicRead(@NonNull BluetoothGatt gatt, @NonNull BluetoothGattCharacteristic characteristic, @NonNull byte[] value, int status) {
            if (characteristic.getUuid().equals(STATUS_UUID)) {
                String curStatus = new String(value, StandardCharsets.UTF_8);
                if (onStatusChanged != null) onStatusChanged.accept(curStatus);
                Log.d(TAG, "Received: " + curStatus);
            }
        }

        @Override
        public void onCharacteristicChanged(BluetoothGatt gatt, BluetoothGattCharacteristic characteristic, byte[] value) {
            if (characteristic.getUuid().equals(STATUS_UUID)) {
                String status = new String(value, StandardCharsets.UTF_8);
                if (onStatusChanged != null) onStatusChanged.accept(status);
                Log.d(TAG, "Received: " + status);
            }
        }

        @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        @Override
        public void onDescriptorWrite(BluetoothGatt gatt, BluetoothGattDescriptor descriptor, int status) {
            if (!descriptor.getUuid().equals(CCCD_UUID)) return;

            if (status != BluetoothGatt.GATT_SUCCESS) {
                Log.e(TAG, "Failed to enable notifications");
                return;
            }

            Log.d(TAG, "Notifications enabled");

            if (statusCharacteristic != null) {
                gatt.readCharacteristic(statusCharacteristic);
            }
        }
    };

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    private void enableNotifications(BluetoothGatt gatt) {
        gatt.setCharacteristicNotification(statusCharacteristic, true);

        BluetoothGattDescriptor descriptor = statusCharacteristic.getDescriptor(CCCD_UUID);

        if (descriptor == null) return;

        if (Build.VERSION.SDK_INT >= 33) {
            gatt.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
        } else {
            descriptor.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
            gatt.writeDescriptor(descriptor);
        }
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    public void sendWifiConfig(String ssid, String password) {
        if (ssid == null || password == null || ssid.isBlank() || password.isBlank()) {
            Log.w(TAG, "Configuration cannot be empty");
            return;
        }
        if (configCharacteristic == null) {
            Log.d(TAG, "Config characteristic is null");
            return;
        }

        String data = ssid + "\n" + password;
        Log.d(TAG, data);

        byte[] bytes = data.getBytes(StandardCharsets.UTF_8);

        if (Build.VERSION.SDK_INT >= 33) {
            gatt.writeCharacteristic(configCharacteristic, bytes, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
        } else {
            configCharacteristic.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);

            configCharacteristic.setValue(bytes);
            gatt.writeCharacteristic(configCharacteristic);
        }
    }
}
