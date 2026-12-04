package com.cloud.NetworkCloudDrive.Models.DTO;

import java.nio.file.Path;

public class FileHandlerDTO {
    private Path currentFile;
    private UserDTO userDTO;
    private boolean createThumbnails;

    public FileHandlerDTO() {
    }

    public FileHandlerDTO(Path currentFile, UserDTO userDTO, boolean createThumbnails) {
        this.currentFile = currentFile;
        this.userDTO = userDTO;
        this.createThumbnails = createThumbnails;
    }

    public Path getCurrentFile() {
        return currentFile;
    }

    public void setCurrentFile(Path currentFile) {
        this.currentFile = currentFile;
    }

    public UserDTO getUserDTO() {
        return userDTO;
    }

    public void setUserDTO(UserDTO userDTO) {
        this.userDTO = userDTO;
    }

    public boolean isCreateThumbnails() {
        return createThumbnails;
    }

    public void setCreateThumbnails(boolean createThumbnails) {
        this.createThumbnails = createThumbnails;
    }
}