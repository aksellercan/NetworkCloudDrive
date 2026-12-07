package com.cloud.NetworkCloudDrive.Services;

import com.cloud.NetworkCloudDrive.Models.FileMetadata;
import com.cloud.NetworkCloudDrive.Models.FolderMetadata;
import com.cloud.NetworkCloudDrive.Persistence.SQLiteDAO;
import com.cloud.NetworkCloudDrive.Repositories.FileSystemRepository;
import com.cloud.NetworkCloudDrive.Repositories.Maintenance.ThumbnailRepository;
import com.cloud.NetworkCloudDrive.Security.EncodingUtility;
import com.cloud.NetworkCloudDrive.Utilities.FileUtility;
import com.cloud.NetworkCloudDrive.Utilities.PathUtility;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.*;

@Service
public class FileSystemService implements FileSystemRepository {
    private final FileUtility fileUtility;
    private final SQLiteDAO sqLiteDAO;
    private final Logger logger = LoggerFactory.getLogger(FileSystemService.class);
    private final EncodingUtility encodingUtility;
    private final PathUtility pathUtility;
    private final ThumbnailRepository thumbnailRepository;

    public FileSystemService(
            FileUtility fileUtility,
            SQLiteDAO sqLiteDAO,
            EncodingUtility encodingUtility,
            PathUtility pathUtility,
            ThumbnailRepository thumbnailRepository) {
        this.fileUtility = fileUtility;
        this.sqLiteDAO = sqLiteDAO;
        this.encodingUtility = encodingUtility;
        this.pathUtility = pathUtility;
        this.thumbnailRepository = thumbnailRepository;
    }

    @Override
    public String removeFile(FileMetadata file) throws Exception {
        //forge encoded name
        String encodedName = encodingUtility.unifiedEncodeBase64(file);
        //find folder
        Path checkExists = fileUtility.returnPathIfItExists(Paths.get(
                pathUtility.getFolderPath(file.getFolderId()), encodedName).toString());
        //remove Folder
        // use nio instead
        if (!Files.deleteIfExists(checkExists))
            throw new FileSystemException(String.format("Failed to remove folder at path %s\n", checkExists));
        sqLiteDAO.deleteFile(file);
        thumbnailRepository.deleteThumbnailByFileID(file.getId());
        return checkExists.toString();
    }

    @Override
    //TODO
    public String removeFolder(FolderMetadata folder) throws IOException {
        return "TODO";
    }

    @Override
    public String updateFolderName(String newName, FolderMetadata folder) {
        String oldName = folder.getName();
        folder.setName(newName);
        sqLiteDAO.saveFolder(folder);
        logger.info("Updated folder of id {} from {} to {}", folder.getId(), oldName, newName);
        return folder.getName();
    }

    @Override
    public String updateFileName(String newName, FileMetadata file) {
        String oldName = file.getName();
        file.setName(newName);
        sqLiteDAO.saveFile(file);
        logger.info("Updated file of id {} from {} to {}", file.getId(), oldName, newName);
        return file.getName();
    }

    @Override
    public String moveFile(FileMetadata targetFile, long folderId) throws Exception {
        String destinationFolder = pathUtility.getFolderPath(folderId);
        String currentFolder = pathUtility.getFolderPath(targetFile.getFolderId());
        //forge base64 name
        String encodedName = encodingUtility.unifiedEncodeBase64(targetFile);
        String newPath = Paths.get(destinationFolder, encodedName).toString();
        //find file
        String oldPath = Paths.get(currentFolder, encodedName).toString();
        logger.info("Move file of Id {} from path {} to {} resulting path {}", targetFile.getId(), oldPath, destinationFolder, newPath);
        Path checkExists = Path.of(oldPath);
        Path checkDestinationExists = Path.of(destinationFolder);
        if (!Files.exists(checkExists, LinkOption.NOFOLLOW_LINKS))
            throw new FileNotFoundException(String.format("File does not exist with name %s at path %s", targetFile.getName(), oldPath));
        if (!Files.exists(checkDestinationExists))
            throw new FileNotFoundException(String.format("Destination folder does not exist at path %s", checkDestinationExists));
        Path updatedPath = Path.of(newPath);
        Path movedFile = Files.move(checkExists, updatedPath);
        if (!Files.exists(movedFile))
            throw new FileSystemException(
                    String.format("Failed to move file with name %s from %s to %s", targetFile.getName(), oldPath, newPath));
        //set new name and path
        targetFile.setFolderId(folderId);
        //save
        sqLiteDAO.saveFile(targetFile);
        return checkDestinationExists.toString();
    }

    @Override
    public String moveFolder(FolderMetadata folder, long destinationFolderId) throws Exception {
        String encodedName = encodingUtility.unifiedEncodeBase64(folder);
        Path currentPath = fileUtility.returnPathIfItExists(pathUtility.getFolderPath(folder.getId()));
        Path destinationPath = fileUtility.returnPathIfItExists(pathUtility.getFolderPath(destinationFolderId));
        /*
        NOTE:
            Paths.get == Path.of (Note Paths.get may be deprecated later)
            source: https://stackoverflow.com/a/58631951/17372695
        */
        Path action = Files.move(currentPath, Paths.get(destinationPath.toString(), encodedName));
        folder.setParentFolderId(destinationFolderId);
        sqLiteDAO.saveFolder(folder);
        return action.toString();
    }
}
