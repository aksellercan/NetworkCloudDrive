package com.cloud.NetworkCloudDrive.Repositories.Legacy;

import com.cloud.NetworkCloudDrive.Models.FileMetadata;
import com.cloud.NetworkCloudDrive.Models.FolderMetadata;
import org.springframework.stereotype.Repository;

import java.io.IOException;

@Repository
public interface LegacyFileSystemRepository {
    @Deprecated
    String updateFolderName(String newName, FolderMetadata folder) throws Exception;

    @Deprecated
    String updateFileName(String newName, FileMetadata file) throws Exception;

    @Deprecated
    String moveFile(FileMetadata targetFile, long folderId) throws Exception;

    String moveFolder(FolderMetadata folder, long destinationFolderId) throws Exception;

    String removeFile(FileMetadata file) throws Exception;

    String removeFolder(FolderMetadata folder) throws IOException;
}
