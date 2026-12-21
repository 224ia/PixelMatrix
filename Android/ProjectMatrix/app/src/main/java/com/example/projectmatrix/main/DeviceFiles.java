package com.example.projectmatrix.main;

import com.example.projectmatrix.records.Frame;
import com.example.projectmatrix.records.RemoteFile;
import com.example.projectmatrix.records.FileContent;
import com.example.projectmatrix.util.Protocol;
import com.example.projectmatrix.network.enums.OperationTypes;
import com.example.projectmatrix.network.enums.ProtocolTypes;
import com.example.projectmatrix.network.TcpClientManager;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class DeviceFiles {
    private final TcpClientManager tcp;
    private final Map<String, FileContent> cache = new HashMap<>();

    public DeviceFiles(TcpClientManager tcp) {
        this.tcp = tcp;
    }

    public void list(Consumer<List<RemoteFile>> callback) {
        cache.clear();
        tcp.request(ProtocolTypes.GET_NAMES, null, 1, data -> {
            List<RemoteFile> remoteFiles = Protocol.decodeJson(data);
            callback.accept(remoteFiles);
        });
    }

    public void getContent(RemoteFile remoteFile, Consumer<FileContent> callback) {
        FileContent cached = cache.get(remoteFile.getKey());
        if (cached != null) {
            callback.accept(cached);
            return;
        }
        tcp.request(ProtocolTypes.OPERATE_SAVED_FILE, Protocol.encodeFileOperation(OperationTypes.GET, remoteFile), 1, data -> {
            List<Frame> frames = Protocol.decodeFileContents(data, remoteFile);
            if (frames == null) return;
            FileContent fileContent = new FileContent(remoteFile, frames);
            cache.put(remoteFile.getKey(), fileContent);
            callback.accept(fileContent);
        });
    }

    public void use(RemoteFile remoteFile) {
        tcp.sendBytes(ProtocolTypes.OPERATE_SAVED_FILE, Protocol.encodeFileOperation(OperationTypes.USE, remoteFile));
    }

    public void delete(RemoteFile remoteFile) {
        tcp.sendBytes(ProtocolTypes.OPERATE_SAVED_FILE, Protocol.encodeFileOperation(OperationTypes.DELETE, remoteFile));
    }
}
