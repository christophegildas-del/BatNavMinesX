package com.example.batnavminesx.bluetooth;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothServerSocket;
import android.bluetooth.BluetoothSocket;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class BluetoothManagerService {

    private static final String TAG = "BT_SYNC";
    private static final String APP_NAME = "BatNavMinesX";
    private static final UUID MY_UUID = UUID.fromString("fa87c0d0-afac-11de-8a39-0800200c9a66");

    public static final int STATE_NONE = 0;
    public static final int STATE_LISTEN = 1;
    public static final int STATE_CONNECTING = 2;
    public static final int STATE_CONNECTED = 3;

    public interface BluetoothEventListener {
        void onStateChanged(int state);
        void onDeviceConnected(String deviceName);
        void onMessageReceived(String message);
        void onError(String errorMessage);
    }

    private final BluetoothAdapter bluetoothAdapter;
    private final Handler mainHandler;
    private BluetoothEventListener listener;

    private AcceptThread acceptThread;
    private ConnectThread connectThread;
    private ConnectedThread connectedThread;
    private int state = STATE_NONE;

    public BluetoothManagerService() {
        this.bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void setListener(BluetoothEventListener listener) {
        this.listener = listener;
    }

    public synchronized int getState() {
        return state;
    }

    private synchronized void setState(int newState) {
        this.state = newState;
        if (listener != null) {
            mainHandler.post(() -> listener.onStateChanged(newState));
        }
    }

    public synchronized void startServer() {
        cancelAllThreads();

        setState(STATE_LISTEN);
        if (acceptThread == null) {
            acceptThread = new AcceptThread();
            acceptThread.start();
        }
    }

    public synchronized void connectToDevice(BluetoothDevice device) {
        if (state == STATE_CONNECTING && connectThread != null) {
            connectThread.cancel();
            connectThread = null;
        }

        if (connectedThread != null) {
            connectedThread.cancel();
            connectedThread = null;
        }

        setState(STATE_CONNECTING);
        connectThread = new ConnectThread(device);
        connectThread.start();
    }

    public synchronized void connected(BluetoothSocket socket, BluetoothDevice device) {
        cancelAllThreads();

        setState(STATE_CONNECTED);
        if (listener != null) {
            String name = "Appareil Bluetooth";
            if (device != null) {
                try {
                    if (device.getName() != null) {
                        name = device.getName();
                    }
                } catch (SecurityException ignored) {
                }
            }
            final String deviceName = name;
            mainHandler.post(() -> listener.onDeviceConnected(deviceName));
        }

        connectedThread = new ConnectedThread(socket);
        connectedThread.start();
    }

    public synchronized void stop() {
        cancelAllThreads();
        setState(STATE_NONE);
    }

    private synchronized void cancelAllThreads() {
        if (connectThread != null) {
            connectThread.cancel();
            connectThread = null;
        }
        if (connectedThread != null) {
            connectedThread.cancel();
            connectedThread = null;
        }
        if (acceptThread != null) {
            acceptThread.cancel();
            acceptThread = null;
        }
    }

    public void sendMessage(String message) {
        ConnectedThread r;
        synchronized (this) {
            if (state != STATE_CONNECTED) {
                Log.w(TAG, "BT write skipped, state=" + state);
                return;
            }
            r = connectedThread;
        }
        if (r != null) {
            byte[] bytes = (message + "\n").getBytes(StandardCharsets.UTF_8);
            Log.d(TAG, "BT write bytes=" + bytes.length + " msg=" + message);
            r.write(bytes);
        }
    }

    private void connectionFailed() {
        setState(STATE_NONE);
        if (listener != null) {
            mainHandler.post(() -> listener.onError("Impossible de se connecter à l'appareil."));
        }
    }

    private void connectionLost() {
        setState(STATE_NONE);
        if (listener != null) {
            mainHandler.post(() -> listener.onError("Connexion Bluetooth perdue."));
        }
    }

    private class AcceptThread extends Thread {
        private final BluetoothServerSocket serverSocket;

        public AcceptThread() {
            BluetoothServerSocket tmp = null;
            try {
                tmp = bluetoothAdapter.listenUsingRfcommWithServiceRecord(APP_NAME, MY_UUID);
            } catch (SecurityException | IOException e) {
                Log.e(TAG, "AcceptThread error", e);
            }
            serverSocket = tmp;
        }

        public void run() {
            BluetoothSocket socket = null;
            while (state != STATE_CONNECTED) {
                try {
                    if (serverSocket != null) {
                        socket = serverSocket.accept();
                    }
                } catch (IOException e) {
                    break;
                }
                if (socket != null) {
                    synchronized (BluetoothManagerService.this) {
                        switch (state) {
                            case STATE_LISTEN:
                            case STATE_CONNECTING:
                                connected(socket, socket.getRemoteDevice());
                                break;
                            case STATE_NONE:
                            case STATE_CONNECTED:
                                try {
                                    socket.close();
                                } catch (IOException ignored) {}
                                break;
                        }
                    }
                }
            }
        }

        public void cancel() {
            try {
                if (serverSocket != null) serverSocket.close();
            } catch (IOException ignored) {}
        }
    }

    private class ConnectThread extends Thread {
        private final BluetoothSocket mmSocket;
        private final BluetoothDevice mmDevice;

        public ConnectThread(BluetoothDevice device) {
            mmDevice = device;
            BluetoothSocket tmp = null;
            try {
                tmp = device.createRfcommSocketToServiceRecord(MY_UUID);
            } catch (SecurityException | IOException e) {
                Log.e(TAG, "ConnectThread error", e);
            }
            mmSocket = tmp;
        }

        public void run() {
            if (bluetoothAdapter != null) {
                try {
                    bluetoothAdapter.cancelDiscovery();
                } catch (SecurityException ignored) {}
            }

            try {
                if (mmSocket != null) {
                    mmSocket.connect();
                }
            } catch (SecurityException | IOException e) {
                try {
                    if (mmSocket != null) mmSocket.close();
                } catch (IOException ignored) {}
                connectionFailed();
                return;
            }

            synchronized (BluetoothManagerService.this) {
                connectThread = null;
            }

            connected(mmSocket, mmDevice);
        }

        public void cancel() {
            try {
                if (mmSocket != null) mmSocket.close();
            } catch (IOException ignored) {}
        }
    }

    private class ConnectedThread extends Thread {
        private final BluetoothSocket mmSocket;
        private final InputStream mmInStream;
        private final OutputStream mmOutStream;

        public ConnectedThread(BluetoothSocket socket) {
            mmSocket = socket;
            InputStream tmpIn = null;
            OutputStream tmpOut = null;
            try {
                tmpIn = socket.getInputStream();
                tmpOut = socket.getOutputStream();
            } catch (IOException ignored) {}

            mmInStream = tmpIn;
            mmOutStream = tmpOut;
        }

        public void run() {
            byte[] buffer = new byte[1024];
            StringBuilder sb = new StringBuilder();
            int bytes;

            while (state == STATE_CONNECTED) {
                try {
                    if (mmInStream != null) {
                        bytes = mmInStream.read(buffer);
                        if (bytes > 0) {
                            String chunk = new String(buffer, 0, bytes, StandardCharsets.UTF_8);
                            sb.append(chunk);

                            int newLineIdx;
                            while ((newLineIdx = sb.indexOf("\n")) != -1) {
                                String msg = sb.substring(0, newLineIdx).trim();
                                sb.delete(0, newLineIdx + 1);
                                if (!msg.isEmpty() && listener != null) {
                                    Log.d(TAG, "BT frame len=" + msg.length());
                                    mainHandler.post(() -> listener.onMessageReceived(msg));
                                }
                            }
                        }
                    }
                } catch (IOException e) {
                    Log.e(TAG, "ConnectedThread read error", e);
                    connectionLost();
                    break;
                }
            }
        }

        public void write(byte[] bytes) {
            try {
                if (mmOutStream != null) {
                    mmOutStream.write(bytes);
                    mmOutStream.flush();
                }
            } catch (IOException e) {
                Log.e(TAG, "ConnectedThread write error", e);
            }
        }

        public void cancel() {
            try {
                if (mmSocket != null) mmSocket.close();
            } catch (IOException ignored) {}
        }
    }
}