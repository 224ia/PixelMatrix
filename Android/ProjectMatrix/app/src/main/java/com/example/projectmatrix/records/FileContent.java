package com.example.projectmatrix.records;

import java.util.List;

public record FileContent(RemoteFile remoteFile, List<Frame> frames) {
}
