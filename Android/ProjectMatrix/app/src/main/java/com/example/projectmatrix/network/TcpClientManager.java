package com.example.projectmatrix.network;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.projectmatrix.network.enums.ProtocolTypes;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.lang.annotation.Target;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.util.Arrays;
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

    private void ensureConnected() throws IOException {
        if (socket == null || socket.isClosed() || out == null) {
            connect();
        }
    }

    private void writeBytes(final ProtocolTypes type, final byte[] data) throws IOException {
        int len = data == null ? 0 : data.length;
        ByteBuffer packet = ByteBuffer.allocate(1 + len).put((byte) type.type);
        if (data != null && len != 0) packet.put(Arrays.copyOf(data, len));
        out.write(packet.array());
        out.flush();
    }

    public void sendBytes(final ProtocolTypes type, final byte[] data) {
        if (type.type < 0 || type.type > 255) return;

        networkExecutor.execute(() -> {
            for (int attempt = 0; attempt < 2; attempt++) {
                try {
                    ensureConnected();
                    writeBytes(type, data);
                    return;
                } catch (IOException e) {
                    Log.e(TAG, "Send failed: " + e.getMessage());
                    closeQuietly();
                }
            }

            Log.e(TAG, "Failed to send data after reconnect.");
        });
    }

    private byte[] receiveBytes(int requiredType) throws IOException {
        while (true) {
            int type = in.readUnsignedByte();
            int length = in.readInt();

            if (length < 0 || length > (1 << 16)) {
                throw new IOException("Invalid message length: " + length);
            }

            byte[] data = new byte[length];
            in.readFully(data);

            if (type == requiredType) {
                return data;
            }

            Log.d(TAG, "Skipped message type: " + type);
        }
    }

    public void request(ProtocolTypes type, byte[] payload, int requiredType, Consumer<byte[]> callback) {
        if (type.type < 0 || type.type >= 255) return;

        networkExecutor.execute(() -> {
            try {
                ensureConnected();
                writeBytes(type, payload);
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
            if (in != null) in.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException ignored) {}
        out = null;
        in = null;
        socket = null;
        Log.d(TAG, "Tcp closed");
    }
}
