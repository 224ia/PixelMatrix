package com.example.projectmatrix.states;

import com.example.projectmatrix.records.RemoteFile;
import com.example.projectmatrix.records.FileContent;

import java.util.List;
import java.util.Map;

public record FilesState(boolean filesOpen, boolean filesLoading, List<RemoteFile> remoteFiles,
                         Map<String, FileContent> cache, FileContent preview, RemoteFile previewRequested) {
}
