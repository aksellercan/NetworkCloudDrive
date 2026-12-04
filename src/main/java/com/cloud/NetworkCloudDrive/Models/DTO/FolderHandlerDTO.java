package com.cloud.NetworkCloudDrive.Models.DTO;

import java.nio.file.Path;

public class FolderHandlerDTO {
    private Path currentFolder;
    private UserDTO userDTO;
    private long folderId;

    public FolderHandlerDTO() {
    }

    public FolderHandlerDTO(Path currentFolder, UserDTO userDTO, long folderId) {
        this.currentFolder = currentFolder;
        this.userDTO = userDTO;
        this.folderId = folderId;
    }

    public Path getCurrentFolder() {
        return currentFolder;
    }

    public void setCurrentFolder(Path currentFolder) {
        this.currentFolder = currentFolder;
    }

    public UserDTO getUserDTO() {
        return userDTO;
    }

    public void setUserDTO(UserDTO userDTO) {
        this.userDTO = userDTO;
    }

    public long getFolderId() {
        return folderId;
    }

    public void setFolderId(long folderId) {
        this.folderId = folderId;
    }
}