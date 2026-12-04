package com.cloud.NetworkCloudDrive.Repositories.Legacy;

import com.cloud.NetworkCloudDrive.Models.FileMetadata;
import com.cloud.NetworkCloudDrive.Models.FolderMetadata;
import org.springframework.core.io.Resource;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Repository;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

@Repository
public interface LegacyFileRepository {
    @Deprecated
    Map<String, ?> uploadFilesOld(MultipartFile[] files, String folderPath, long folderId) throws IOException, ExecutionException, InterruptedException;

    @Async
    @Deprecated
    CompletableFuture<Resource> getFileOld(FileMetadata file, String path) throws Exception;

    FolderMetadata createFolder(String folderName, long folderId) throws Exception;

    @Deprecated
    FolderMetadata createFolderOld(String folderName, long folderId) throws Exception;

}
