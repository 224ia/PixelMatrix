package com.example.projectmatrix.network.enums;

public enum OperationTypes {
    USE(0),
    DELETE(1),
    GET(2);

    public final int type;
    OperationTypes(int type) {
        this.type = type;
    }
}
