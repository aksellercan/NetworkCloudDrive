package com.cloud.NetworkCloudDrive.Controllers.Legacy;

import com.cloud.NetworkCloudDrive.Models.DTO.UpdateFileNameDTO;
import com.cloud.NetworkCloudDrive.Models.DTO.UpdateFilePathDTO;
import com.cloud.NetworkCloudDrive.Models.DTO.UpdateFolderNameDTO;
import com.cloud.NetworkCloudDrive.Models.DTO.UpdateFolderPathDTO;
import com.cloud.NetworkCloudDrive.Models.FileMetadata;
import com.cloud.NetworkCloudDrive.Models.FolderMetadata;
import com.cloud.NetworkCloudDrive.Models.Response.JSONErrorResponse;
import com.cloud.NetworkCloudDrive.Models.Response.JSONMapResponse;
import com.cloud.NetworkCloudDrive.Models.Response.JSONResponse;
import com.cloud.NetworkCloudDrive.Repositories.InformationRepository;
import com.cloud.NetworkCloudDrive.Repositories.Legacy.LegacyFileSystemRepository;
import com.cloud.NetworkCloudDrive.Security.EncodingUtility;
import com.cloud.NetworkCloudDrive.Sessions.UserSession;
import com.cloud.NetworkCloudDrive.Utilities.PathUtility;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping(path = "legacy/filesystem")
public class LegacyFileSystemController {
    private final Logger logger = LoggerFactory.getLogger(LegacyFileSystemController.class);
    private final InformationRepository informationRepository;
    private final LegacyFileSystemRepository legacyFileSystemRepository;
    private final EncodingUtility encodingUtility;
    private final PathUtility pathUtility;
    private final UserSession userSession;

    public LegacyFileSystemController(
            InformationRepository informationRepository,
            LegacyFileSystemRepository legacyFileSystemRepository,
            EncodingUtility encodingUtility,
            PathUtility pathUtility,
            UserSession userSession) {
        this.informationRepository = informationRepository;
        this.legacyFileSystemRepository = legacyFileSystemRepository;
        this.encodingUtility = encodingUtility;
        this.pathUtility = pathUtility;
        this.userSession = userSession;
    }

    @PatchMapping(value = "file/rename")
    @CacheEvict(value = "file_info", allEntries = true)
    public @ResponseBody ResponseEntity<JSONResponse> updateFileName(@RequestBody UpdateFileNameDTO updateFileNameDTO) {
        try {
            FileMetadata oldFile = informationRepository.getFileMetadata(updateFileNameDTO.getFile_id());
            String oldName = oldFile.getName();
            String updatedPath = legacyFileSystemRepository.updateFileName(updateFileNameDTO.getName(), oldFile);
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).
                    body(new JSONResponse("Updated file with Id %d from %s to %s. Updated path %s",
                            updateFileNameDTO.getFile_id(), oldName, updateFileNameDTO.getName(), updatedPath));
        } catch (Exception e) {
            logger.error("Cannot update name: {}", e.getMessage());
            return ResponseEntity.badRequest().contentType(MediaType.APPLICATION_JSON).
                    body(new JSONErrorResponse(e, "Failed to update file with Id %d: %s", updateFileNameDTO.getFile_id(), e.getMessage()));
        }
    }

    @PatchMapping(value = "folder/rename")
    @CacheEvict(value = "folder_info", allEntries = true)
    public @ResponseBody ResponseEntity<JSONResponse> updateFolderName(@RequestBody UpdateFolderNameDTO updateFolderNameDTO) {
        try {
            FolderMetadata oldFolder = informationRepository.getFolderMetadata(updateFolderNameDTO.getFolder_id());
            String oldName = encodingUtility.decodedBase32SplitArray(oldFolder.getName())[1];
            String updatedPath = legacyFileSystemRepository.updateFolderName(updateFolderNameDTO.getName(), oldFolder);
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).
                    body(new JSONResponse("Updated folder name with Id %d from %s to %s. Updated path %s",
                            updateFolderNameDTO.getFolder_id(), oldName, updateFolderNameDTO.getName(), updatedPath));
        } catch (Exception e) {
            logger.error("Cannot update folder name. {}", e.getMessage());
            return ResponseEntity.badRequest().contentType(MediaType.APPLICATION_JSON).
                    body(new JSONErrorResponse(e,
                            "Failed to update folder with Id %d: %s", updateFolderNameDTO.getFolder_id(), e.getMessage()));
        }
    }

    @PostMapping(value = "folder/move")
    public @ResponseBody ResponseEntity<JSONResponse> moveFile(@RequestBody UpdateFolderPathDTO updateFolderPathDTO) {
        try {
            FolderMetadata folderToMove = informationRepository.getFolderMetadata(updateFolderPathDTO.getFormer_folder_id());
            String oldPath = pathUtility.resolvePathFromIdString(folderToMove.getPath());
            String newPath = legacyFileSystemRepository.moveFolder(folderToMove, updateFolderPathDTO.getDestination_folder_id());
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).
                    body(new JSONMapResponse(
                            Map.of("old_path", oldPath, "new_path", newPath),
                            "Successfully moved folder with Id %d", updateFolderPathDTO.getFormer_folder_id()));
        } catch (Exception e) {
            logger.error("Cannot move folder. {}", e.getMessage());
            return ResponseEntity.badRequest().contentType(MediaType.APPLICATION_JSON).
                    body(new JSONErrorResponse(e,
                            "Failed to move folder with Id %d: %s", updateFolderPathDTO.getFormer_folder_id(), e.getMessage()));
        }
    }

    @PostMapping(value = "file/move")
    public @ResponseBody ResponseEntity<JSONResponse> moveFile(@RequestBody UpdateFilePathDTO updateFilePathDTO) {
        try {
            FileMetadata fileToMove = informationRepository.getFileMetadata(updateFilePathDTO.getFile_id());
            String oldPath = (updateFilePathDTO.getFolder_id() > 0 ?
                    pathUtility.resolvePathFromIdString(informationRepository.getFolderMetadata(updateFilePathDTO.getFolder_id()).getPath())
                    :
                    userSession.getName());
            logger.info("old path controller {}", oldPath);
            String newPath = legacyFileSystemRepository.moveFile(fileToMove, updateFilePathDTO.getFolder_id());
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).
                    body(new JSONResponse("Moved file with Id %d from %s to %s", updateFilePathDTO.getFile_id(), oldPath, newPath));
        } catch (Exception e) {
            logger.error("Cannot move name: {}", e.getMessage());
            return ResponseEntity.badRequest().contentType(MediaType.APPLICATION_JSON).
                    body(new JSONErrorResponse(e, "Failed to move file with Id %d: %s", updateFilePathDTO.getFile_id(), e.getMessage()));
        }
    }

    @DeleteMapping(value = "folder/remove")
    @CacheEvict(value = "folder_info", allEntries = true)
    public @ResponseBody ResponseEntity<JSONResponse> removeFolder(@RequestParam long folderid) {
        try {
            FolderMetadata folderToRemove = informationRepository.getFolderMetadata(folderid);
            String oldPath = legacyFileSystemRepository.removeFolder(folderToRemove);
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).
                    body(new JSONResponse("Folder with Id %d at path %s was successfully removed", folderToRemove.getId(), oldPath));
        } catch (Exception e) {
            logger.error("Cannot remove folder #{}: {}", folderid, e.getMessage());
            return ResponseEntity.badRequest().contentType(MediaType.APPLICATION_JSON).
                    body(new JSONErrorResponse(e, "Failed remove folder with Id %d", folderid));
        }
    }

    @DeleteMapping(value = "file/remove", produces = MediaType.APPLICATION_JSON_VALUE)
    @CacheEvict(value = "file_info", allEntries = true)
    public @ResponseBody ResponseEntity<JSONResponse> removeFile(@RequestParam long fileid) {
        try {
            FileMetadata fileToRemove = informationRepository.getFileMetadata(fileid);
            String oldPath = legacyFileSystemRepository.removeFile(fileToRemove);
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).
                    body(new JSONResponse("file with Id %d at path %s was successfully removed", fileToRemove.getId(), oldPath));
        } catch (Exception e) {
            logger.error("Cannot remove file #{}: {}", fileid, e.getMessage());
            return ResponseEntity.badRequest().contentType(MediaType.APPLICATION_JSON).
                    body(new JSONErrorResponse(e, "Failed remove file with Id %d: %s", fileid, e.getMessage()));
        }
    }
}
