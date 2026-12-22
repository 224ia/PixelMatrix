package com.example.projectmatrix.util;

import android.util.Log;

import com.example.projectmatrix.records.Frame;
import com.example.projectmatrix.records.RemoteFile;
import com.example.projectmatrix.network.enums.OperationTypes;
import com.example.projectmatrix.main.PixelEditor;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Protocol {
    public static byte[] encodeImage(String name, int[] pixels) {
        byte[] nameBytes = name.getBytes(StandardCharsets.UTF_8);
        int len = nameBytes.length;

        byte[] matrix = MatrixConverter.convertMatrixToByteArray(pixels);

        ByteBuffer data = ByteBuffer.allocate(2 + len + matrix.length);
        data.putShort((short) len);
        data.put(nameBytes);
        data.put(matrix);

        return data.array();
    }

    public static byte[] encodeAnimation(String name, List<Frame> frames) {
        final int PIXEL_COUNT = PixelEditor.SIZE;
        int frameSize = PIXEL_COUNT * PIXEL_COUNT * 3;

        byte[] nameBytes = name.getBytes(StandardCharsets.UTF_8);
        int len = nameBytes.length;

        int framesCount = frames.size();

        int dataLen = 0;
        dataLen += 2; // Name length
        dataLen += len; // Name
        dataLen += 1; // Frames count
        dataLen += frames.size() * (frameSize + 2); // Frames data (delay after this frame and pixel colors)

        ByteBuffer data = ByteBuffer.allocate(dataLen);
        data.putShort((short) len);
        data.put(nameBytes);
        data.put((byte) framesCount);
        for (Frame frame : frames) {
            data.putShort((short) frame.delay());
            data.put(MatrixConverter.convertMatrixToByteArray(frame.pixels()));
        }

        return data.array();
    }

    public static byte[] encodeFileOperation(OperationTypes operationType, RemoteFile remoteFile) {
        byte[] nameBytes = remoteFile.name().getBytes(StandardCharsets.UTF_8);
        int len = nameBytes.length;

        ByteBuffer data = ByteBuffer.allocate(4 + len);
        data.put((byte) operationType.type);
        data.put((byte) (remoteFile.type() == RemoteFile.Type.IMAGE ? 0 : 1));
        data.putShort((short) len);
        data.put(nameBytes);

        return data.array();
    }

    public static List<RemoteFile> decodeJson(byte[] data) {
        String json = new String(data, StandardCharsets.UTF_8);
        try {
            JSONObject root = new JSONObject(json);
            JSONArray files = root.getJSONArray("files");

            List<RemoteFile> remoteFiles = new ArrayList<>();
            for (int i = 0; i < files.length(); i++) {
                JSONObject file = files.getJSONObject(i);
                RemoteFile remoteFile = new RemoteFile(
                        "image".equals(file.getString("type")) ? RemoteFile.Type.IMAGE : RemoteFile.Type.ANIM,
                        file.getString("name"),
                        file.getInt("size")
                );
                remoteFiles.add(remoteFile);
            }
            return remoteFiles;
        } catch (JSONException e) {
            Log.w("Protocol", "Failed to decode Json", e);
            return List.of();
        }
    }

    public static List<Frame> decodeFileContents(byte[] data, RemoteFile remoteFile) {
        int length = data.length;

        final int PIXEL_COUNT = PixelEditor.SIZE;
        final int frameSize = PIXEL_COUNT * PIXEL_COUNT * 3;

        if (remoteFile.type() == RemoteFile.Type.IMAGE) {
            if (length != frameSize) {
                Log.d("Protocol", "Invalid image data size");
                return null;
            }

            int[] colors = MatrixConverter.convertByteArrayToColors(data);

            Frame frame = new Frame(0, colors, -1);
            return List.of(frame);
        } else if (remoteFile.type() == RemoteFile.Type.ANIM) {
            if (length == 0 || length % (frameSize + 2) != 0) {
                Log.d("Protocol", "Invalid anim data size");
                return null;
            }

            ArrayList<Frame> frames = new ArrayList<>();
            for (int i = 0; i < length; i += frameSize + 2) {
                int delay = ((data[i] & 0xFF) << 8) | (data[i + 1] & 0xFF);

                byte[] frameBytes = Arrays.copyOfRange(data, i + 2, i + frameSize + 2);
                int[] colors = MatrixConverter.convertByteArrayToColors(frameBytes);

                frames.add(new Frame(0, colors, delay));
            }
            return frames;
        }
        return null;
    }
}
