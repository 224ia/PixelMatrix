package com.example.projectmatrix.records;

public record RemoteFile(Type type, String name, int size) {
    public enum Type { IMAGE, ANIM }
    public String getKey() {
        return String.format("%s:%s", type, name);
    }
    public String getDisplayName() {
        int i = name.lastIndexOf('.');
        return i == -1 ? name : name.substring(0, i);
    }
}