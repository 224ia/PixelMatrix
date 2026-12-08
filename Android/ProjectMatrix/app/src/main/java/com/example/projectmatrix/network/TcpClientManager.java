package com.example.projectmatrix.network;

import android.util.Log;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.Objects;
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

    public void sendBytes(final int type, final byte[] data) {
        if (type < 0 || type > 255) return;

        networkExecutor.execute(() -> {
            for (int attempt = 0; attempt < 2; attempt++) {
                try {
                    if (socket == null || socket.isClosed() || out == null) {
                        connect();
                    }

                    out.writeByte(type);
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

    public void receiveBytes(Consumer<byte[]> callback) {
        Thread receiveThread = new Thread(() -> {
            try {
                int type = in.readUnsignedByte();
                switch (type) {
                    case 0: {
                        // Got JSON with names and sizes
                        int length = in.readInt();
                        if (length < 0 || length > (1L << 16)) {
                            throw new IOException("Invalid JSON length");
                        }
                        byte[] data = new byte[length];
                        in.readFully(data);

                        if (callback != null) callback.accept(data);

                        break;
                    }
                }
            } catch (IOException e) {
                Log.e(TAG, Objects.requireNonNull(e.getMessage()));
            }
        });
        receiveThread.start();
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
    }
}
