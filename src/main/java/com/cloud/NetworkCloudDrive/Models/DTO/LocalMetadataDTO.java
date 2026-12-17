package com.cloud.NetworkCloudDrive.Models.DTO;

import com.cloud.NetworkCloudDrive.Models.Enum.System.EncodeFormatTypes;

public class LocalMetadataDTO {
    private Long id;
    private String key;
    private EncodeFormatTypes type;
    private Long userId;

    public LocalMetadataDTO(Long id, String key, EncodeFormatTypes type, Long userId) {
        this.id = id;
        this.key = key;
        this.type = type;
        this.userId = userId;
    }

    public EncodeFormatTypes getType() {
        return type;
    }

    public Long getId() {
        return id;
    }

    public String getKey() {
        return key;
    }

    public Long getUserId() {
        return userId;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public void setType(EncodeFormatTypes type) {
        this.type = type;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }
}
