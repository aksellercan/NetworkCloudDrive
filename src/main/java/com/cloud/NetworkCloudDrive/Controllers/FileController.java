package com.cloud.NetworkCloudDrive.Controllers;

import com.cloud.NetworkCloudDrive.Models.DTO.CreateFolderDTO;
import com.cloud.NetworkCloudDrive.Models.Enum.UploadOptions;
import com.cloud.NetworkCloudDrive.Models.FileMetadata;
import com.cloud.NetworkCloudDrive.Models.FolderMetadata;
import com.cloud.NetworkCloudDrive.Models.Response.JSONErrorResponse;
import com.cloud.NetworkCloudDrive.Models.Response.JSONResponse;
import com.cloud.NetworkCloudDrive.Repositories.FileRepository;
import com.cloud.NetworkCloudDrive.Repositories.InformationRepository;
import com.cloud.NetworkCloudDrive.Utilities.PathUtility;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.sql.SQLException;

@RestController
@RequestMapping(path = "file")
public class FileController {
    private final FileRepository fileRepository;
    private final InformationRepository informationRepository;
    private final Logger logger = LoggerFactory.getLogger(FileController.class);
    private final PathUtility pathUtility;

    public FileController(
            InformationRepository informationRepository,
            PathUtility pathUtility,
            FileRepository fileRepository) {
        this.informationRepository = informationRepository;
        this.pathUtility = pathUtility;
        this.fileRepository = fileRepository;
    }

    @PostMapping("upload")
    public ResponseEntity<?> uploadFile(@RequestParam MultipartFile[] files, @RequestParam long folderid) {
        try {
            if (files.length == 0)
                throw new NullPointerException("No files provided");
            String folderPath = pathUtility.getFolderPath(folderid);
            logger.info("folder path {}", folderPath);
            return ResponseEntity.ok().body(fileRepository.uploadFiles(files, folderPath, folderid));
        } catch (FileAlreadyExistsException fileAlreadyExistsException) {
            logger.error("File already exists at destination {}", fileAlreadyExistsException.getMessage());
            return ResponseEntity.badRequest().body(new JSONErrorResponse(fileAlreadyExistsException));
        } catch (SQLException sqlException) {
            logger.error("SQL error occurred {}", sqlException.getMessage());
            return ResponseEntity.internalServerError().body(new JSONErrorResponse(sqlException, "SQL error occurred"));
        } catch (Exception e) {
            logger.error("Failed to upload file. {}", e.getMessage());
            return ResponseEntity.internalServerError().body(new JSONErrorResponse(e, "Failed to upload file"));
        }
    }

    @PostMapping(value = "upload", params = {"files", "folderid", "options"})
    public ResponseEntity<?> uploadFile(@RequestParam MultipartFile[] files, @RequestParam long folderid, @RequestParam UploadOptions options) {
        try {
            if (files.length == 0)
                throw new NullPointerException("No files provided");
            String folderPath = pathUtility.getFolderPath(folderid);
            return ResponseEntity.ok().body(fileRepository.uploadFiles(files, folderPath, folderid));
        } catch (FileAlreadyExistsException fileAlreadyExistsException) {
            logger.error("File already exists at destination {}", fileAlreadyExistsException.getMessage());
            return ResponseEntity.badRequest().body(new JSONErrorResponse(fileAlreadyExistsException));
        } catch (SQLException sqlException) {
            logger.error("SQL error occurred {}", sqlException.getMessage());
            return ResponseEntity.internalServerError().body(new JSONErrorResponse(sqlException, "SQL error occurred"));
        } catch (Exception e) {
            logger.error("Failed to upload file. {}", e.getMessage());
            return ResponseEntity.internalServerError().body(new JSONErrorResponse(e, "Failed to upload file"));
        }
    }

    @GetMapping(value = "download", version = "2.0")
    public ResponseEntity<?> downloadFile(@RequestParam long fileid) throws Exception {
        FileMetadata metadata = informationRepository.getFileMetadata(fileid);
        String actualPath = pathUtility.getFolderPath(metadata.getFolderId());
        String decodedFileName = metadata.getName();
        String safeQuotes = decodedFileName.replace("\"", "\\\"");
        String serialize = URLEncoder.encode(safeQuotes, StandardCharsets.UTF_8);
        Resource file = fileRepository.getFile(metadata, actualPath).get();
        return ResponseEntity.ok().
                header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + serialize + "\" ")
                .contentType(MediaType.parseMediaType(metadata.getMimiType()))
                .contentLength(metadata.getSize())
                .body(file);
    }

    @PostMapping(value = "create/folder", version = "2.0")
    public ResponseEntity<?> createFolder(@RequestBody CreateFolderDTO folderDTO) throws Exception {
        FolderMetadata folderMetadata = fileRepository.createFolder(folderDTO.getName(), folderDTO.getFolder_id());
        folderMetadata.setPath(pathUtility.imperativePathResolver(folderMetadata.getId()));
        return ResponseEntity.ok().body(folderMetadata);
    }

    @PatchMapping(value = "mark", params = {"m", "fid"})
    public ResponseEntity<?> markFile(@RequestParam("m") boolean mark, @RequestParam("fid") long fileId) {
        try {
            fileRepository.markFile(mark, fileId);
            return ResponseEntity.ok().body(new JSONResponse("Marked file as %s successfully", mark));
        } catch (Exception e) {
            logger.error("Error marking file. {}", e.getMessage());
            return ResponseEntity.internalServerError().body(new JSONErrorResponse(e, "Internal Error"));
        }
    }

    @PatchMapping(value = "mark", params = {"m", "flid"})
    public ResponseEntity<?> markFolder(@RequestParam("m") boolean mark, @RequestParam("flid") long folderId) {
        try {
            fileRepository.markFolder(mark, folderId);
            return ResponseEntity.ok().body(new JSONResponse("Marked folder as %s successfully", mark));
        } catch (Exception e) {
            logger.error("Error marking folder. {}", e.getMessage());
            return ResponseEntity.internalServerError().body(new JSONErrorResponse(e, "Internal Error"));
        }
    }
}
