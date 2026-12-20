package com.example.projectmatrix.controllers;

import android.graphics.Bitmap;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.projectmatrix.Frame;
import com.example.projectmatrix.MatrixConverter;
import com.example.projectmatrix.network.TcpClientManager;
import com.example.projectmatrix.views.PixelEditor;

import java.nio.charset.StandardCharsets;

public class EditorViewModel extends ViewModel {
    private final PixelEditor editor = new PixelEditor();
    private final FrameList frames = new FrameList();
    private TcpClientManager tcpClientManager;
    private final MutableLiveData<EditorState> state = new MutableLiveData<>();

    public LiveData<EditorState> getState() { return state; }

    public void setTcpClientManager(TcpClientManager tcpClientManager) {
        this.tcpClientManager = tcpClientManager;
    }

    public void down(int x, int y) {
        publishPixels(editor.down(x, y));
    }
    public void move(int x, int y) {
        publishPixels(editor.move(x, y));
    }
    public void up() {
        publishPixels(editor.up());
    }

    public void clear(boolean send) {
        publishPixels(editor.clear(send));
    }

    public void setPaintColor(int color) {
        if (editor.getPaintColor() == color) return;
        editor.setPaintColor(color);
        publish(false);
    }

    public void setPaintSize(int size) {
        if (editor.getPaintSize() == size) return;
        editor.setPaintSize(size);
        publish(false);
    }

    public void setPaintMode(PixelEditor.PaintModes paintMode) {
        if (editor.getPaintMode() == paintMode) return;
        editor.setPaintMode(paintMode);
        publish(false);
    }

    public void undo() {
        publishPixels(editor.undo());
    }

    public void redo() {
        publishPixels(editor.redo());
    }
    public void setPixels(int[] pixels, boolean send) {
        publishPixels(editor.setPixels(pixels, send));
    }

    public int[] getPixels() {
        return editor.getPixels().clone();
    }

    public void addFrame() {
        publish(frames.add(editor.getPixels(), 200));
    }

    public void selectFrame(int index) {
        frames.select(index);
        publish(true);
    }

    public void changeFrameDelay(int index, int delay) {
        frames.setDelay(index, delay);
        publish(false);
    }

    public void moveFrame(int from, int to) {
        frames.move(from, to);
        publish(false);
    }

    public void sendAnimation(String name) {

    }

    public void sendImage(String name) {

    }

    private void publishPixels(boolean sendToDevice) {
        frames.updateSelected(editor.getPixels());
        publish(sendToDevice);
    }

    private void publish(boolean sendToDevice) {
        int[] pixels = editor.getPixels();
        state.setValue(new EditorState(pixels, editor.getPaintColor(), editor.getPaintSize(), editor.getPaintMode(),
                editor.canUndo(), editor.canRedo(), frames.snapshot(), frames.getSelectedIndex()));
        if (sendToDevice && tcpClientManager != null) {
            tcpClientManager.sendBytes(0, MatrixConverter.convertMatrixToByteArray(pixels));
        }
    }
}
