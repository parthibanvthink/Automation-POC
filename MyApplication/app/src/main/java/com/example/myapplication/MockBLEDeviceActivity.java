package com.example.myapplication;

import android.Manifest;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.*;
import android.util.Log;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Random;
import java.util.UUID;

public class MockBLEDeviceActivity extends AppCompatActivity {

    private static final String TAG = "MockBLE";
    private static final int PERMISSION_REQUEST_CODE = 1001;

    private BluetoothAdapter btAdapter;
    private BluetoothLeAdvertiser advertiser;
    private BluetoothGattServer gattServer;
    private Handler mainHandler;

    private EditText nameField;
    private Button startBtn, stopBtn, sendTagBtn;
    private TextView statusView, logView;

    private BluetoothDevice lastConnected;
    private boolean advertising = false;
    private boolean notificationsEnabled = false;
    private String deviceName = "UR-D6AD";
    private Random random = new Random();
    private String testEPC = "E26878433999116429542769";

    private static final UUID SERVICE_UUID = UUID.fromString("6e400001-b5a3-f393-e0a9-e50e24dcca9e");
    private static final UUID TX_CHAR_UUID = UUID.fromString("6e400003-b5a3-f393-e0a9-e50e24dcca9e");
    private static final UUID RX_CHAR_UUID = UUID.fromString("6e400002-b5a3-f393-e0a9-e50e24dcca9e");
    private static final UUID CCCD_UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mock_bledevice);

        mainHandler = new Handler(Looper.getMainLooper());
        setupViews();
        checkPermissions();
        setupBluetooth();
    }

    private void setupViews() {
        nameField = findViewById(R.id.deviceNameEditText);
        startBtn = findViewById(R.id.startAdvertisingButton);
        stopBtn = findViewById(R.id.stopAdvertisingButton);
        sendTagBtn = findViewById(R.id.sendTagButton);
        statusView = findViewById(R.id.statusTextView);
        logView = findViewById(R.id.tagCountTextView);

        nameField.setText(deviceName);
        logView.setText("Ready");

        startBtn.setOnClickListener(v -> startAdvertising());
        stopBtn.setOnClickListener(v -> stopAdvertising());
        sendTagBtn.setOnClickListener(v -> sendSingleTag());
        sendTagBtn.setEnabled(false);
    }

    private void checkPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_ADVERTISE) != PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {

                ActivityCompat.requestPermissions(this, new String[]{
                        Manifest.permission.BLUETOOTH_ADVERTISE,
                        Manifest.permission.BLUETOOTH_CONNECT,
                        Manifest.permission.BLUETOOTH_SCAN
                }, PERMISSION_REQUEST_CODE);
            }
        }
    }

    private void setupBluetooth() {
        BluetoothManager manager = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        btAdapter = manager.getAdapter();

        if (btAdapter == null || !btAdapter.isEnabled()) {
            Toast.makeText(this, "Bluetooth not available/enabled", Toast.LENGTH_SHORT).show();
            return;
        }

        advertiser = btAdapter.getBluetoothLeAdvertiser();
        if (advertiser == null) {
            Toast.makeText(this, "BLE Advertising not supported", Toast.LENGTH_SHORT).show();
        } else {
            setupGattServer(manager);
        }
    }

    private void setupGattServer(BluetoothManager manager) {
        gattServer = manager.openGattServer(this, gattCallback);
        BluetoothGattService service = new BluetoothGattService(SERVICE_UUID, BluetoothGattService.SERVICE_TYPE_PRIMARY);

        BluetoothGattCharacteristic txChar = new BluetoothGattCharacteristic(
                TX_CHAR_UUID,
                BluetoothGattCharacteristic.PROPERTY_NOTIFY | BluetoothGattCharacteristic.PROPERTY_READ,
                BluetoothGattCharacteristic.PERMISSION_READ
        );
        BluetoothGattDescriptor cccd = new BluetoothGattDescriptor(CCCD_UUID,
                BluetoothGattDescriptor.PERMISSION_READ | BluetoothGattDescriptor.PERMISSION_WRITE);
        txChar.addDescriptor(cccd);

        BluetoothGattCharacteristic rxChar = new BluetoothGattCharacteristic(
                RX_CHAR_UUID,
                BluetoothGattCharacteristic.PROPERTY_WRITE | BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE,
                BluetoothGattCharacteristic.PERMISSION_WRITE
        );

        service.addCharacteristic(txChar);
        service.addCharacteristic(rxChar);

        if (gattServer != null) {
            gattServer.addService(service);
        }
    }

    private final BluetoothGattServerCallback gattCallback = new BluetoothGattServerCallback() {
        @Override
        public void onConnectionStateChange(BluetoothDevice device, int status, int newState) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                lastConnected = device;
                log("Connected: " + device.getAddress());
                runOnUiThread(() -> {
                    statusView.setText("Connected: " + device.getAddress());
                    sendTagBtn.setEnabled(true);
                });
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                log("Disconnected");
                lastConnected = null;
                notificationsEnabled = false;
                runOnUiThread(() -> {
                    statusView.setText("Advertising as: " + deviceName);
                    sendTagBtn.setEnabled(false);
                });
            }
        }

        @Override
        public void onCharacteristicReadRequest(BluetoothDevice device, int requestId, int offset,
                                                BluetoothGattCharacteristic characteristic) {
            log("Read request: " + characteristic.getUuid());
            gattServer.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, new byte[0]);
        }

        @Override
        public void onCharacteristicWriteRequest(BluetoothDevice device, int requestId,
                                                 BluetoothGattCharacteristic characteristic,
                                                 boolean preparedWrite, boolean responseNeeded,
                                                 int offset, byte[] value) {
            if (value != null && value.length > 0) {
                String hex = bytesToHex(value);
                log("RX: " + hex);

                // Check if this is an inventory command (0x22 or 0x27)
                if (value.length >= 5 &&
                        (value[0] & 0xFF) == 0xA5 &&
                        (value[1] & 0xFF) == 0x5A) {

                    int cmdCode = value[4] & 0xFF;
                    log("Command code: 0x" + String.format("%02X", cmdCode));

                    // For inventory commands, send response immediately
                    if (cmdCode == 0x22 || cmdCode == 0x27) {
                        log("INVENTORY CMD - Responding immediately");
                        byte[] tagResponse = buildSingleTagResponse();
                        gattServer.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, tagResponse);

                        // Also send via notification for redundancy
                        mainHandler.postDelayed(() -> {
                            sendNotification(device, tagResponse);
                        }, 50);
                        return;
                    }
                }

                handleCommand(device, value);
            }

            if (responseNeeded) {
                gattServer.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value);
            }
        }

        @Override
        public void onDescriptorWriteRequest(BluetoothDevice device, int requestId,
                                             BluetoothGattDescriptor descriptor,
                                             boolean preparedWrite, boolean responseNeeded,
                                             int offset, byte[] value) {
            if (descriptor.getUuid().equals(CCCD_UUID)) {
                descriptor.setValue(value);

                if (value != null && value.length >= 2 &&
                        Arrays.equals(value, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)) {
                    notificationsEnabled = true;
                    log("Notifications ENABLED");
                } else {
                    notificationsEnabled = false;
                    log("Notifications DISABLED");
                }
            }

            if (responseNeeded) {
                gattServer.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value);
            }
        }
    };

    private void handleCommand(BluetoothDevice device, byte[] command) {
        if (command.length < 5) return;
        if ((command[0] & 0xFF) != 0xA5 || (command[1] & 0xFF) != 0x5A) return;

        int cmdCode = command[4] & 0xFF;

        mainHandler.postDelayed(() -> {
            switch (cmdCode) {
                case 0x02:
                    sendBattery(device);
                    break;
                case 0x34:
                    sendTemperature(device);
                    break;
                case 0xE4:
                    sendModuleInfo(device);
                    break;
                case 0x21:
                    sendFirmware(device);
                    break;
                case 0x80:
                    sendSuccess(device, 0x80);
                    break;
                case 0x22:
                case 0x27:
                    sendSingleTagData(device);
                    break;
                default:
                    log("Unknown cmd: 0x" + String.format("%02X", cmdCode));
                    sendSuccess(device, cmdCode);
                    break;
            }
        }, 50);
    }

    private void sendBattery(BluetoothDevice device) {
        int battery = 85 + random.nextInt(10);
        byte[] response = {
                (byte)0xA5, (byte)0x5A, 0x00, 0x02,
                0x02, (byte)battery,
                0x00, 0x0D, 0x0A
        };
        response[6] = calculateChecksum(response, 6);
        sendNotification(device, response);
        log("Sent Battery: " + battery + "%");
    }

    private void sendTemperature(BluetoothDevice device) {
        int temp = 25 + random.nextInt(10);
        byte[] response = {
                (byte)0xA5, (byte)0x5A, 0x00, 0x02,
                0x34, (byte)temp,
                0x00, 0x0D, 0x0A
        };
        response[6] = calculateChecksum(response, 6);
        sendNotification(device, response);
        log("Sent Temp: " + temp + "°C");
    }

    private void sendFirmware(BluetoothDevice device) {
        String fw = "v2.1.0";
        byte[] fwBytes = fw.getBytes(StandardCharsets.UTF_8);

        byte[] response = new byte[4 + 1 + fwBytes.length + 1 + 2];
        response[0] = (byte)0xA5;
        response[1] = (byte)0x5A;
        response[2] = 0x00;
        response[3] = (byte)(1 + fwBytes.length);
        response[4] = 0x21;
        System.arraycopy(fwBytes, 0, response, 5, fwBytes.length);
        response[response.length - 3] = calculateChecksum(response, response.length - 3);
        response[response.length - 2] = 0x0D;
        response[response.length - 1] = 0x0A;

        sendNotification(device, response);
        log("Sent Firmware: " + fw);
    }

    private void sendModuleInfo(BluetoothDevice device) {
        String model = "UR-D6AD";
        String fw = "v2.1.0";
        byte[] modelBytes = model.getBytes(StandardCharsets.UTF_8);
        byte[] fwBytes = fw.getBytes(StandardCharsets.UTF_8);

        byte[] response = new byte[4 + 1 + 1 + modelBytes.length + 1 + fwBytes.length + 1 + 2];
        int pos = 0;
        response[pos++] = (byte)0xA5;
        response[pos++] = (byte)0x5A;
        response[pos++] = 0x00;
        response[pos++] = (byte)(1 + 1 + modelBytes.length + 1 + fwBytes.length);
        response[pos++] = (byte)0xE4;
        response[pos++] = (byte)modelBytes.length;
        System.arraycopy(modelBytes, 0, response, pos, modelBytes.length);
        pos += modelBytes.length;
        response[pos++] = (byte)fwBytes.length;
        System.arraycopy(fwBytes, 0, response, pos, fwBytes.length);
        pos += fwBytes.length;
        response[pos++] = calculateChecksum(response, pos);
        response[pos++] = 0x0D;
        response[pos] = 0x0A;

        sendNotification(device, response);
        log("Sent Module Info");
    }

    private void sendSuccess(BluetoothDevice device, int cmdCode) {
        byte[] response = {
                (byte)0xA5, (byte)0x5A, 0x00, 0x02,
                (byte)cmdCode, 0x00,
                0x00, 0x0D, 0x0A
        };
        response[6] = calculateChecksum(response, 6);
        sendNotification(device, response);
    }

    private void sendSingleTag() {
        if (lastConnected != null && notificationsEnabled) {
            sendSingleTagData(lastConnected);
        } else {
            Toast.makeText(this, "Device not connected or notifications not enabled", Toast.LENGTH_SHORT).show();
        }
    }

    private void sendSingleTagData(BluetoothDevice device) {
        byte[] response = buildSingleTagResponse();
        sendNotification(device, response);
        log("Sent Tag: " + testEPC + " RSSI: -62");
    }

    private byte[] buildSingleTagResponse() {
        byte[] epcBytes = hexStringToByteArray(testEPC);
        int rssi = -62;

        byte[] tagData = new byte[1 + epcBytes.length + 1];
        tagData[0] = (byte) epcBytes.length;
        System.arraycopy(epcBytes, 0, tagData, 1, epcBytes.length);
        tagData[1 + epcBytes.length] = (byte) (rssi & 0xFF);

        int dataLen = 2 + tagData.length;
        byte[] response = new byte[4 + dataLen + 1 + 2];

        response[0] = (byte) 0xA5;
        response[1] = (byte) 0x5A;
        response[2] = (byte) ((dataLen >> 8) & 0xFF);
        response[3] = (byte) (dataLen & 0xFF);
        response[4] = (byte) 0x22;
        response[5] = (byte) 0x01;

        System.arraycopy(tagData, 0, response, 6, tagData.length);

        int checksumPos = 6 + tagData.length;
        response[checksumPos] = calculateChecksum(response, checksumPos);
        response[checksumPos + 1] = 0x0D;
        response[checksumPos + 2] = 0x0A;

        return response;
    }

    private byte[] hexStringToByteArray(String hex) {
        int len = hex.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                    + Character.digit(hex.charAt(i + 1), 16));
        }
        return data;
    }

    private byte calculateChecksum(byte[] data, int length) {
        int sum = 0;
        for (int i = 0; i < length; i++) {
            sum += (data[i] & 0xFF);
        }
        return (byte)(sum & 0xFF);
    }

    private void sendNotification(BluetoothDevice device, byte[] data) {
        if (device == null || !notificationsEnabled) return;

        BluetoothGattService service = gattServer.getService(SERVICE_UUID);
        if (service == null) return;

        BluetoothGattCharacteristic txChar = service.getCharacteristic(TX_CHAR_UUID);
        if (txChar == null) return;

        txChar.setValue(data);

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) return;

        gattServer.notifyCharacteristicChanged(device, txChar, false);
        log("TX: " + bytesToHex(data));
    }

    private void startAdvertising() {
        if (advertiser == null) return;

        deviceName = nameField.getText().toString().trim();
        if (deviceName.isEmpty()) return;

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_ADVERTISE) != PackageManager.PERMISSION_GRANTED) return;

        btAdapter.setName(deviceName);

        AdvertiseSettings settings = new AdvertiseSettings.Builder()
                .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_BALANCED)
                .setConnectable(true)
                .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM)
                .setTimeout(0)
                .build();

        AdvertiseData data = new AdvertiseData.Builder()
                .setIncludeDeviceName(true)
                .addServiceUuid(new ParcelUuid(SERVICE_UUID))
                .build();

        advertiser.startAdvertising(settings, data, advCallback);
        advertising = true;
        updateUI();
        log("Started advertising");
    }

    private void stopAdvertising() {
        if (advertiser != null && advertising) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_ADVERTISE) != PackageManager.PERMISSION_GRANTED) return;
            advertiser.stopAdvertising(advCallback);
            advertising = false;
            updateUI();
            log("Stopped advertising");
        }
    }

    private void updateUI() {
        runOnUiThread(() -> {
            if (advertising) {
                statusView.setText(lastConnected != null ? "Connected: " + lastConnected.getAddress() : "Advertising: " + deviceName);
                startBtn.setEnabled(false);
                stopBtn.setEnabled(true);
                nameField.setEnabled(false);
            } else {
                statusView.setText("Not advertising");
                startBtn.setEnabled(true);
                stopBtn.setEnabled(false);
                nameField.setEnabled(true);
            }
        });
    }

    private final AdvertiseCallback advCallback = new AdvertiseCallback() {
        @Override
        public void onStartSuccess(AdvertiseSettings settingsInEffect) {
            log("Advertising started successfully");
        }

        @Override
        public void onStartFailure(int errorCode) {
            log("Advertising failed: " + errorCode);
            advertising = false;
            updateUI();
        }
    };

    private void log(String message) {
        Log.d(TAG, message);
        runOnUiThread(() -> logView.setText(message));
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X ", b));
        }
        return sb.toString().trim();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopAdvertising();
        if (gattServer != null) {
            gattServer.close();
            gattServer = null;
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            if (!allGranted) {
                Toast.makeText(this, "Bluetooth permissions required", Toast.LENGTH_LONG).show();
            }
        }
    }
}