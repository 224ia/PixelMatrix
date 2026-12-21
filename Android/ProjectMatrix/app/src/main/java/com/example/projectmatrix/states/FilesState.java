package com.example.projectmatrix.states;

import com.example.projectmatrix.records.RemoteFile;
import com.example.projectmatrix.records.FileContent;

import java.util.List;

public record FilesState(boolean filesOpen, boolean filesLoading, List<RemoteFile> remoteFiles,
                         FileContent preview, RemoteFile previewRequested) {
}
