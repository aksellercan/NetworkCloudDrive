package com.cloud.NetworkCloudDrive.Models.Enum.System;

public enum DEFAULTS {
    DEFAULT_SIZE_OF_KEY(32),
    MAX_SIZE_OF_KEY(128),
    MIN_SIZE_OF_KEY(4);

    private final int size;

    DEFAULTS(int size) {
        this.size = size;
    }

    public int getSize() {
        return size;
    }
}
