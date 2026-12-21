package com.example.projectmatrix.network.enums;

public enum ProtocolTypes {
    IMAGE(0),
    IMAGE_WITH_SAVE(1),
    ANIM(2),
    BRIGHTNESS(3),
    GET_NAMES(4),
    NULL(5),
    OPERATE_SAVED_FILE(6);

    public final int type;
    ProtocolTypes(int type) {
        this.type = type;
    }
}
