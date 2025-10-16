package com.example.myapplication;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.AdvertiseCallback;
import android.bluetooth.le.AdvertiseData;
import android.bluetooth.le.AdvertiseSettings;
import android.bluetooth.le.BluetoothLeAdvertiser;
import android.content.Context;
import android.os.Bundle;
import android.os.ParcelUuid;
import android.util.Log;

import androidx.activity.EdgeToEdge;
import androidx.annotation.RequiresPermission;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.AdvertiseCallback;
import android.bluetooth.le.AdvertiseData;
import android.bluetooth.le.AdvertiseSettings;
import android.bluetooth.le.BluetoothLeAdvertiser;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.ParcelUuid;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import java.util.UUID;

import java.util.UUID;
import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattServer;
import android.bluetooth.BluetoothGattServerCallback;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.AdvertiseCallback;
import android.bluetooth.le.AdvertiseData;
import android.bluetooth.le.AdvertiseSettings;
import android.bluetooth.le.BluetoothLeAdvertiser;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.UUID;

public class MainActivity2 extends AppCompatActivity {


    private static final String TAG = "MockBLEDevice";
    private static final int PERMISSION_REQUEST_CODE = 1001;

    // Gallagher device characteristics (from the Flutter app)
    private static final String GALLAGHER_SERVICE_UUID = "00000200-f53f-420f-aebe-6d1e2cab6f20";
    private static final String LIVE_WEIGHT_CHAR_UUID = "00000201-f53f-420f-aebe-6d1e2cab6f20";
    private static final String LOCKED_WEIGHT_CHAR_UUID = "00000202-f53f-420f-aebe-6d1e2cab6f20";
    private static final String LOCK_WEIGHT_CHAR_UUID = "00000209-f53f-420f-aebe-6d1e2cab6f20";
    private static final String WEIGHT_UNIT_CHAR_UUID = "00000204-f53f-420f-aebe-6d1e2cab6f20";

    // R6 UHF Reader characteristics (example)
    private static final String R6_SERVICE_UUID = "0000180f-0000-1000-8000-00805f9b34fb";
    private static final String R6_CHAR_UUID = "00002a19-0000-1000-8000-00805f9b34fb";

    private BluetoothAdapter bluetoothAdapter;
    private BluetoothLeAdvertiser bluetoothLeAdvertiser;
    private BluetoothGattServer gattServer;
    private BluetoothGattService gallagherService;
    private BluetoothGattService r6Service;

    private EditText deviceNameEditText;
    private Button startAdvertisingButton;
    private Button stopAdvertisingButton;
    private TextView statusTextView;

    private boolean isAdvertising = false;
    private String currentDeviceName = "W-0001"; // Default Gallagher device name


    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
//        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main2);
//        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
//            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
//            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
//            return insets;
//        });

        initializeViews();
        checkPermissions();
        initializeBluetooth();
        setupGattServer();


    }



    private void initializeViews() {
        deviceNameEditText = findViewById(R.id.deviceNameEditText);
        startAdvertisingButton = findViewById(R.id.startAdvertisingButton);
        stopAdvertisingButton = findViewById(R.id.stopAdvertisingButton);
        statusTextView = findViewById(R.id.statusTextView);

        deviceNameEditText.setText(currentDeviceName);

        startAdvertisingButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startAdvertising();
            }
        });

        stopAdvertisingButton.setOnClickListener(new View.OnClickListener() {
            @RequiresPermission(Manifest.permission.BLUETOOTH_ADVERTISE)
            @Override
            public void onClick(View v) {
                stopAdvertising();
            }
        });
    }

    private void checkPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_ADVERTISE)
                    != PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
                            != PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN)
                            != PackageManager.PERMISSION_GRANTED) {

                ActivityCompat.requestPermissions(this, new String[]{
                        Manifest.permission.BLUETOOTH_ADVERTISE,
                        Manifest.permission.BLUETOOTH_CONNECT,
                        Manifest.permission.BLUETOOTH_SCAN
                }, PERMISSION_REQUEST_CODE);
            }
        }
    }

    private void initializeBluetooth() {
        BluetoothManager bluetoothManager = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        bluetoothAdapter = bluetoothManager.getAdapter();

        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled()) {
            Toast.makeText(this, "Bluetooth is not available or not enabled", Toast.LENGTH_SHORT).show();
            return;
        }

        bluetoothLeAdvertiser = bluetoothAdapter.getBluetoothLeAdvertiser();
        if (bluetoothLeAdvertiser == null) {
            Toast.makeText(this, "BLE Advertising not supported", Toast.LENGTH_SHORT).show();
        }
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    private void setupGattServer() {
//        gattServer = bluetoothAdapter.openGattServer(this, gattServerCallback);

        // Create Gallagher service
        gallagherService = new BluetoothGattService(
                UUID.fromString(GALLAGHER_SERVICE_UUID),
                BluetoothGattService.SERVICE_TYPE_PRIMARY
        );

        // Add characteristics
        addGallagherCharacteristics();

        // Create R6 service
        r6Service = new BluetoothGattService(
                UUID.fromString(R6_SERVICE_UUID),
                BluetoothGattService.SERVICE_TYPE_PRIMARY
        );

        addR6Characteristics();

        // Add services to GATT server
        gattServer.addService(gallagherService);
        gattServer.addService(r6Service);
    }

    private void addGallagherCharacteristics() {
        // Live Weight Characteristic
        BluetoothGattCharacteristic liveWeightChar = new BluetoothGattCharacteristic(
                UUID.fromString(LIVE_WEIGHT_CHAR_UUID),
                BluetoothGattCharacteristic.PROPERTY_READ | BluetoothGattCharacteristic.PROPERTY_NOTIFY,
                BluetoothGattCharacteristic.PERMISSION_READ
        );

        // Locked Weight Characteristic
        BluetoothGattCharacteristic lockedWeightChar = new BluetoothGattCharacteristic(
                UUID.fromString(LOCKED_WEIGHT_CHAR_UUID),
                BluetoothGattCharacteristic.PROPERTY_READ | BluetoothGattCharacteristic.PROPERTY_NOTIFY,
                BluetoothGattCharacteristic.PERMISSION_READ
        );

        // Lock Weight Characteristic
        BluetoothGattCharacteristic lockWeightChar = new BluetoothGattCharacteristic(
                UUID.fromString(LOCK_WEIGHT_CHAR_UUID),
                BluetoothGattCharacteristic.PROPERTY_WRITE | BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE,
                BluetoothGattCharacteristic.PERMISSION_WRITE
        );

        // Weight Unit Characteristic
        BluetoothGattCharacteristic weightUnitChar = new BluetoothGattCharacteristic(
                UUID.fromString(WEIGHT_UNIT_CHAR_UUID),
                BluetoothGattCharacteristic.PROPERTY_READ | BluetoothGattCharacteristic.PROPERTY_NOTIFY,
                BluetoothGattCharacteristic.PERMISSION_READ
        );

        gallagherService.addCharacteristic(liveWeightChar);
        gallagherService.addCharacteristic(lockedWeightChar);
        gallagherService.addCharacteristic(lockWeightChar);
        gallagherService.addCharacteristic(weightUnitChar);
    }

    private void addR6Characteristics() {
        BluetoothGattCharacteristic r6Char = new BluetoothGattCharacteristic(
                UUID.fromString(R6_CHAR_UUID),
                BluetoothGattCharacteristic.PROPERTY_READ | BluetoothGattCharacteristic.PROPERTY_WRITE |
                        BluetoothGattCharacteristic.PROPERTY_NOTIFY,
                BluetoothGattCharacteristic.PERMISSION_READ | BluetoothGattCharacteristic.PERMISSION_WRITE
        );

        r6Service.addCharacteristic(r6Char);
    }

    private void startAdvertising() {
        if (bluetoothLeAdvertiser == null) {
            Toast.makeText(this, "BLE Advertising not supported", Toast.LENGTH_SHORT).show();
            return;
        }

        currentDeviceName = deviceNameEditText.getText().toString().trim();
        if (currentDeviceName.isEmpty()) {
            Toast.makeText(this, "Please enter a device name", Toast.LENGTH_SHORT).show();
            return;
        }

        AdvertiseSettings settings = new AdvertiseSettings.Builder()
                .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_BALANCED)

                .setConnectable(true)
                .build();

        AdvertiseData data = new AdvertiseData.Builder()
                .setIncludeDeviceName(true)
                .build();

        bluetoothLeAdvertiser.startAdvertising(settings, data, advertiseCallback);
        isAdvertising = true;

        updateUI();
        Log.d(TAG, "Started advertising as: " + currentDeviceName);
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_ADVERTISE)
    private void stopAdvertising() {
        if (bluetoothLeAdvertiser != null && isAdvertising) {
            bluetoothLeAdvertiser.stopAdvertising(advertiseCallback);
            isAdvertising = false;
            updateUI();
            Log.d(TAG, "Stopped advertising");
        }
    }

    private void updateUI() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (isAdvertising) {
                    statusTextView.setText("Advertising as: " + currentDeviceName);
                    startAdvertisingButton.setEnabled(false);
                    stopAdvertisingButton.setEnabled(true);
                } else {
                    statusTextView.setText("Not advertising");
                    startAdvertisingButton.setEnabled(true);
                    stopAdvertisingButton.setEnabled(false);
                }
            }
        });
    }

    private AdvertiseCallback advertiseCallback = new AdvertiseCallback() {
        @Override
        public void onStartSuccess(AdvertiseSettings settingsInEffect) {
            Log.d(TAG, "Advertising started successfully");
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(MainActivity2.this, "Advertising started", Toast.LENGTH_SHORT).show();
                }
            });
        }

        @Override
        public void onStartFailure(int errorCode) {
            Log.e(TAG, "Advertising failed with error: " + errorCode);
            isAdvertising = false;
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(MainActivity2.this, "Advertising failed: " + errorCode, Toast.LENGTH_SHORT).show();
                    updateUI();
                }
            });
        }
    };

    private BluetoothGattServerCallback gattServerCallback = new BluetoothGattServerCallback() {
        @Override
        public void onConnectionStateChange(BluetoothDevice device, int status, int newState) {
            Log.d(TAG, "Connection state changed: " + newState);
            if (newState == BluetoothGatt.STATE_CONNECTED) {
                runOnUiThread(new Runnable() {
                    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
                    @Override
                    public void run() {
                        Toast.makeText(MainActivity2.this, "Device connected: " + device.getName(), Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }

        @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        @Override
        public void onCharacteristicReadRequest(BluetoothDevice device, int requestId, int offset,
                                                BluetoothGattCharacteristic characteristic) {
            Log.d(TAG, "Characteristic read request: " + characteristic.getUuid());

            // Return mock data based on characteristic
            byte[] value = getMockCharacteristicValue(characteristic);
            gattServer.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value);
        }

        @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        @Override
        public void onCharacteristicWriteRequest(BluetoothDevice device, int requestId,
                                                 BluetoothGattCharacteristic characteristic, boolean preparedWrite, boolean responseNeeded,
                                                 int offset, byte[] value) {
            Log.d(TAG, "Characteristic write request: " + characteristic.getUuid());

            if (responseNeeded) {
                gattServer.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value);
            }
        }
    };

    private byte[] getMockCharacteristicValue(BluetoothGattCharacteristic characteristic) {
        String uuid = characteristic.getUuid().toString();

        if (uuid.equals(LIVE_WEIGHT_CHAR_UUID) || uuid.equals(LOCKED_WEIGHT_CHAR_UUID)) {
            // Return mock weight value (e.g., 150.5 kg)
            double weight = 150.5;
            return doubleToByteArray(weight);
        } else if (uuid.equals(WEIGHT_UNIT_CHAR_UUID)) {
            // Return weight unit (0 = kg, 1 = lbs)
            return new byte[]{0};
        }

        return new byte[]{0};
    }

    private byte[] doubleToByteArray(double value) {
        long bits = Double.doubleToLongBits(value);
        return new byte[]{
                (byte) (bits & 0xff),
                (byte) ((bits >> 8) & 0xff),
                (byte) ((bits >> 16) & 0xff),
                (byte) ((bits >> 24) & 0xff),
                (byte) ((bits >> 32) & 0xff),
                (byte) ((bits >> 40) & 0xff),
                (byte) ((bits >> 48) & 0xff),
                (byte) ((bits >> 56) & 0xff)
        };
    }

    @RequiresPermission(allOf = {Manifest.permission.BLUETOOTH_ADVERTISE, Manifest.permission.BLUETOOTH_CONNECT})
    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopAdvertising();
        if (gattServer != null) {
            gattServer.close();
        }
    }
}