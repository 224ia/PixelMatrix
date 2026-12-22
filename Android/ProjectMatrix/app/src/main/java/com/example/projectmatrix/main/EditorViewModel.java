package com.example.projectmatrix.main;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.projectmatrix.util.MatrixConverter;
import com.example.projectmatrix.records.RemoteFile;
import com.example.projectmatrix.states.EditorState;
import com.example.projectmatrix.records.FileContent;
import com.example.projectmatrix.states.FilesState;
import com.example.projectmatrix.util.Protocol;
import com.example.projectmatrix.network.enums.ProtocolTypes;
import com.example.projectmatrix.network.TcpClientManager;

import java.util.List;
import java.util.Map;

public class EditorViewModel extends ViewModel {
    private TcpClientManager tcpClientManager;

    private final PixelEditor editor = new PixelEditor();
    private final FrameList frames = new FrameList();
    private DeviceFiles files;

    private final MutableLiveData<EditorState> editorState = new MutableLiveData<>();
    private final MutableLiveData<FilesState> filesState = new MutableLiveData<>();
    private boolean filesOpen, filesLoading;
    private List<RemoteFile> remoteFiles;
    private Map<String, FileContent> cache;
    private FileContent preview;
    private RemoteFile previewRequested;

    public LiveData<EditorState> getEditorState() { return editorState; }
    public LiveData<FilesState> getFilesState() { return filesState; }

    public void setTcpClientManager(TcpClientManager tcpClientManager) {
        this.tcpClientManager = tcpClientManager;
        files = new DeviceFiles(tcpClientManager);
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
        publish(editor.setPixels(frames.get(index).pixels(), true));
    }

    public void changeFrameDelay(int index, int delay) {
        frames.setDelay(index, delay);
        publish(false);
    }

    public void moveFrame(int from, int to) {
        frames.move(from, to);
        publish(false);
    }

    public void send(String name) {
        if (frames.size() > 0) {
            sendAnimation(name);
        } else {
            sendImage(name);
        }
    }

    private void sendImage(String name) {
        byte[] data = Protocol.encodeImage(name, editor.getPixels());
        tcpClientManager.sendBytes(ProtocolTypes.IMAGE_WITH_SAVE, data);
    }

    private void sendAnimation(String name) {
        byte[] data = Protocol.encodeAnimation(name, frames.snapshot());
        tcpClientManager.sendBytes(ProtocolTypes.ANIM, data);

        frames.clear();
        publish(false);
    }

    public void openFiles() {
        filesOpen = true;
        refreshFiles();
    }

    private void refreshFiles() {
        filesLoading = true;
        publishFiles();

        files.list((list, cache) -> {
            remoteFiles = list;
            this.cache = cache;
            filesLoading = false;
            publishFiles();
        });
    }

    public void closeFiles() {
        filesOpen = false;
        preview = null;
        previewRequested = null;

        publishFiles();
    }

    public void useFile(RemoteFile remoteFile) {
        files.use(remoteFile);
    }

    public void deleteFile(RemoteFile remoteFile) {
        files.delete(remoteFile);
        refreshFiles();
    }

    public void loadFile(RemoteFile remoteFile) {
        files.getContent(remoteFile, fileContent -> {
            if (remoteFile.type() == RemoteFile.Type.IMAGE) {
                frames.select(-1);
                publishPixels(editor.setPixels(fileContent.frames().get(0).pixels(), true));
            } else {
                frames.addAll(fileContent.frames());
                int last = frames.size() - 1;
                frames.select(last);
                publish(editor.setPixels(frames.get(last).pixels(), false));
            }
        });
    }

    public void previewFile(RemoteFile remoteFile) {
        previewRequested = remoteFile;
        files.getContent(remoteFile, fileContent -> {
            if (!remoteFile.equals(previewRequested)) return;
            preview = fileContent;
            publishFiles();
        });
    }

    public void closePreview() {
        previewRequested = null;
        preview = null;

        publishFiles();
    }

    private void publishPixels(boolean sendToDevice) {
        frames.updateSelected(editor.getPixels());
        publish(sendToDevice);
    }

    private void publish(boolean sendToDevice) {
        int[] pixels = editor.getPixels();
        editorState.setValue(new EditorState(pixels, editor.getPaintColor(), editor.getPaintSize(), editor.getPaintMode(),
                editor.canUndo(), editor.canRedo(), frames.snapshot(), frames.getSelectedIndex()));
        if (sendToDevice && tcpClientManager != null) {
            tcpClientManager.sendBytes(ProtocolTypes.IMAGE, MatrixConverter.convertMatrixToByteArray(pixels));
        }
    }

    private void publishFiles() {
        filesState.setValue(new FilesState(filesOpen, filesLoading, remoteFiles, cache, preview, previewRequested));
    }
}
