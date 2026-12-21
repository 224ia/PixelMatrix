package com.example.projectmatrix.network;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.projectmatrix.network.enums.ProtocolTypes;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public class TcpClientManager {
    private static final String TAG = "TcpClientManager";

    private Socket socket;
    private DataOutputStream out;
    private DataInputStream in;
    private String savedHost;
    private final int savedPort;

    private final ExecutorService networkExecutor = Executors.newSingleThreadExecutor();

    private final Handler main = new Handler(Looper.getMainLooper());

    public TcpClientManager(final String host, final int port) {
        this.savedHost = host;
        this.savedPort = port;

        networkExecutor.execute(() -> {
            try {
                connect();
            } catch (IOException e) {
                Log.e(TAG, "Initial connection failed: " + e.getMessage());
            }
        });
    }

    public void changeHostIp(final String ip) {
        this.savedHost = ip;

        networkExecutor.execute(() -> {
            try {
                connect();
            } catch (IOException e) {
                Log.e(TAG, "Initial connection failed: " + e.getMessage());
            }
        });
    }

    private void connect() throws IOException {
        closeQuietly();

        Log.d(TAG, "Connecting to " + savedHost + ":" + savedPort);

        socket = new Socket(savedHost, savedPort);
        socket.setTcpNoDelay(true);
        out = new DataOutputStream(socket.getOutputStream());
        in = new DataInputStream(socket.getInputStream());

        Log.d(TAG, "Connected!");
    }

    public void sendBytes(final ProtocolTypes type, final byte[] data) {
        if (type.type < 0 || type.type > 255) return;

        networkExecutor.execute(() -> {
            for (int attempt = 0; attempt < 2; attempt++) {
                try {
                    if (socket == null || socket.isClosed() || out == null) {
                        connect();
                    }

                    out.writeByte(type.type);
                    if (data != null && data.length != 0) {
                        byte[] copy = data.clone();
                        out.write(copy);
                    }
                    out.flush();

                    return;

                } catch (IOException e) {
                    Log.e(TAG, "Send failed: " + e.getMessage());
                    closeQuietly();
                }
            }

            Log.e(TAG, "Failed to send data after reconnect.");
        });
    }

    private byte[] receiveBytes(int requiredType) {
        try {
            while (true) {
                int type = in.readUnsignedByte();
                int length = in.readInt();

                if (length < 0 || length > (1 << 16)) {
                    Log.w(TAG, "Invalid message length: " + length);
                }

                byte[] data = new byte[length];
                in.readFully(data);

                if (type == requiredType) {
                    return data;
                }

                Log.d(TAG, "Skipped message type: " + type);
            }
        } catch (IOException e) {
            Log.e(TAG, "Receive failed", e);
            closeQuietly();
        }
        return null;
    }

    public void request(ProtocolTypes type, byte[] payload, int requiredType, Consumer<byte[]> callback) {
        if (type.type < 0 || type.type >= 255) return;

        networkExecutor.execute(() -> {
            try {
                if (socket == null || socket.isClosed() || out == null || in == null) {
                    connect();
                }
                sendBytes(type, payload);
                byte[] received = receiveBytes(requiredType);
                main.post(() -> callback.accept(received));
            } catch (IOException e) {
                Log.e(TAG, "Network error", e);
                closeQuietly();
            }
        });
    }

    public void closeQuietly() {
        try {
            if (out != null) out.close();
            if (in != null) {
                in.close();
                Log.d(TAG, "Closing");
            }
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException ignored) {}
        out = null;
        in = null;
        socket = null;
    }
}
