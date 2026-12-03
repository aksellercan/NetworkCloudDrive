package com.cloud.NetworkCloudDrive.Services;

import com.cloud.NetworkCloudDrive.Models.DTO.FileListItemDTO;
import com.cloud.NetworkCloudDrive.Models.DTO.FolderListItemDTO;
import com.cloud.NetworkCloudDrive.Models.Enum.FilterListEnum;
import com.cloud.NetworkCloudDrive.Models.Enum.SortListEnum;
import com.cloud.NetworkCloudDrive.Models.FileMetadata;
import com.cloud.NetworkCloudDrive.Models.FolderMetadata;
import com.cloud.NetworkCloudDrive.Persistence.SQLiteDAO;
import com.cloud.NetworkCloudDrive.Repositories.FileSystemRepository;
import com.cloud.NetworkCloudDrive.Repositories.Maintenance.ThumbnailRepository;
import com.cloud.NetworkCloudDrive.Security.EncodingUtility;
import com.cloud.NetworkCloudDrive.Sessions.UserSession;
import com.cloud.NetworkCloudDrive.Utilities.FileUtility;
import com.cloud.NetworkCloudDrive.Utilities.PathUtility;
import com.cloud.NetworkCloudDrive.Utilities.SortAndFilterUtility;
import com.cloud.NetworkCloudDrive.Utilities.UserUtility;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.*;
import java.sql.SQLException;
import java.util.*;
import java.util.stream.Stream;

@Service
public class FileSystemService implements FileSystemRepository {
    private final FileUtility fileUtility;
    private final UserSession userSession;
    private final SQLiteDAO sqLiteDAO;
    private final Logger logger = LoggerFactory.getLogger(FileSystemService.class);
    private final EncodingUtility encodingUtility;
    private final UserUtility userUtility;
    private final PathUtility pathUtility;
    private final ThumbnailRepository thumbnailRepository;
    private final SortAndFilterUtility sortAndFilterUtility;

    public FileSystemService(
            UserSession userSession,
            FileUtility fileUtility,
            SQLiteDAO sqLiteDAO,
            EncodingUtility encodingUtility,
            UserUtility userUtility,
            PathUtility pathUtility,
            ThumbnailRepository thumbnailRepository,
            SortAndFilterUtility sortAndFilterUtility) {
        this.userSession = userSession;
        this.fileUtility = fileUtility;
        this.sqLiteDAO = sqLiteDAO;
        this.encodingUtility = encodingUtility;
        this.userUtility = userUtility;
        this.pathUtility = pathUtility;
        this.thumbnailRepository = thumbnailRepository;
        this.sortAndFilterUtility = sortAndFilterUtility;
    }

    @Override
    public Map<String, List<?>> listFiles(long folderId, SortListEnum sort, FilterListEnum filter, String filterQuery) throws IOException {
        List<Path> fileList = fileUtility.getFileAndFolderPathsFromFolder(Path.of(pathUtility.getFolderPath(folderId)));
        List<List<?>> results = checkAndCollectFilesAndFolders(fileList);
        return listHandler(sort, filter, filterQuery, results);
    }

    private List<List<?>> checkAndCollectFilesAndFolders(List<Path> filePaths) {
        List<FileListItemDTO> fileList = new LinkedList<>();
        List<FolderListItemDTO> folderList = new LinkedList<>();
        for (Path file : filePaths) {
            //ignore dotfiles
            if (fileUtility.isIgnoredFile(file.getFileName().toString())) {
                logger.debug("file skip {}", file.getFileName());
                continue;
            }
            logger.debug("file/folder in queue {}", file);
            String[] arrayString = encodingUtility.decodedBase32SplitArray(file.getFileName().toString());
            long actualFileId = Long.parseLong(arrayString[0]);
//            String actualFileName = arrayString[1];
            if (Files.isRegularFile(file)) {
                FileMetadata foundFile = sqLiteDAO.queryFileMetadata(actualFileId, userSession.getId());
                if (foundFile == null) {
                    continue;
                }
                FileListItemDTO fileListItemDTO = new FileListItemDTO(foundFile);
//                fileListItemDTO.setName(actualFileName);
                fileList.add(fileListItemDTO);
                continue;
            }
            FolderMetadata foundFolderMetadata = sqLiteDAO.queryFolderMetadata(actualFileId, userSession.getId());
            if (foundFolderMetadata == null) {
                continue;
            }
            FolderListItemDTO folderListItemDTO = new FolderListItemDTO(foundFolderMetadata);
//            folderListItemDTO.setName(actualFileName);
            folderList.add(folderListItemDTO);
        }
        return List.of(fileList, folderList);
    }

    private List<FileListItemDTO> getRecentFiles() {
        List<FileListItemDTO> allFilesUnsorted = sqLiteDAO.getAllFilesBelongingToUserAsDTO(userSession.getId());
        return allFilesUnsorted.stream()
                .filter(f1 -> f1.getLastAccessedAt() != null)
                .sorted((f1, f2) -> f1.getLastAccessedAt().compareTo(f2.getLastAccessedAt()) * -1)
                .toList();
    }

    private List<?> getRecentFolders() {
        List<FolderListItemDTO> allFoldersUnsorted = sqLiteDAO.getAllFoldersBelongingToUserAsDTO(userSession.getId());
        return allFoldersUnsorted.stream()
                .filter(f1 -> f1.getLastAccessedAt() != null)
                .sorted(Comparator.comparing(FolderListItemDTO::getLastAccessedAt).reversed())
                .toList();
    }

    @Override
    public Map<String, List<?>> collectAllRecents() {
        return Map.of("files", getRecentFiles(), "folders", getRecentFolders());
    }

    @Override
    public Map<String, List<?>> collectAllRecents(Integer page, Integer size) {
        if (page != null || size != null) {
            return collectAllRecentsPageable(
                    PageRequest.of(
                            Objects.requireNonNullElse(page, 0),
                            Objects.requireNonNullElse(size, 10)));
        }
        return collectAllRecents();
    }

    @Override
    public Map<String, List<?>> collectAllMarked(SortListEnum sort, FilterListEnum filter, String filterQuery) {
        List<List<?>> results = new ArrayList<>();
        results.add(sqLiteDAO.listAllMarkedFiles(userSession.getId(), true));
        results.add(sqLiteDAO.listAllMarkedFolders(userSession.getId(), true));
        return listHandler(sort, filter, filterQuery, results);
    }

    private Map<String, List<?>> listHandler(SortListEnum sort, FilterListEnum filter, String filterQuery, List<List<?>> results) {
        if ((sort != null) && (filter != null)) {
            return sortAndFilterUtility.combineBothOptions(
                    (Stream<FileListItemDTO>) results.get(0).stream(),
                    (Stream<FolderListItemDTO>) results.get(1).stream(),
                    sort,
                    filter,
                    filterQuery
            );
        }
        if (sort != null) {
            return sortAndFilterUtility.sortFileList(
                    sort,
                    (Stream<FileListItemDTO>) results.get(0).stream(),
                    (Stream<FolderListItemDTO>) results.get(1).stream()
            );
        }
        if (filter != null) {
            return sortAndFilterUtility.filterFileList(
                    filter,
                    (Stream<FileListItemDTO>) results.get(0).stream(),
                    (Stream<FolderListItemDTO>) results.get(1).stream(),
                    Objects.requireNonNullElse(filterQuery, "")
            );
        }
        return Map.of("files", results.get(0),
                "folders", results.get(1));
    }

    @Override
    public Map<String, List<?>> collectAllMarkedPageable(Pageable pageable) {
        return Map.of("files", sqLiteDAO.listAllMarkedFilesPageable(userSession.getId(), true, pageable),
                "folders", sqLiteDAO.listAllMarkedFoldersPageable(userSession.getId(), true, pageable));
    }

    @Override
    public Map<String, List<?>> collectAllRecentsPageable(Pageable pageable) {
        return Map.of("files", getRecentFilesPageable(pageable), "folders", getRecentFoldersPageable(pageable));
    }

    @Override
    public List<FileListItemDTO> getRecentFilesPageable(Pageable pageable) {
        return sqLiteDAO.getAllFilesBelongingToUserAsDTOPageable(userSession.getId(), pageable);
    }

    @Override
    public List<?> getRecentFoldersPageable(Pageable pageable) {
        return sqLiteDAO.getAllFoldersBelongingToUserAsDTOPageable(userSession.getId(), pageable);
    }

    @Override
    public Map<String, List<?>> getListOfMetadataFromPath(List<Path> filePaths) throws SQLException {
        List<List<?>> results = checkAndCollectFilesAndFolders(filePaths);
        return Map.of(
                "files", results.get(0),
                "folders", results.get(1)
        );
    }

    @Override
    public Map<String, List<?>> getListOfMetadataFromPath(List<Path> filePaths, SortListEnum sortListEnum) throws SQLException {
        logger.debug("Sorted by: {}", sortListEnum.name());
        List<List<?>> results = checkAndCollectFilesAndFolders(filePaths);
        return sortAndFilterUtility.sortFileList(
                sortListEnum,
                (Stream<FileListItemDTO>) results.get(0).stream(),
                (Stream<FolderListItemDTO>) results.get(1).stream()
        );
    }

    @Override
    public Map<String, List<?>> getListOfMetadataFromPath(List<Path> filePaths, FilterListEnum filterListEnum) throws SQLException {
        logger.debug("Filter by: {}", filterListEnum.name());
        List<List<?>> results = checkAndCollectFilesAndFolders(filePaths);
        return sortAndFilterUtility.filterFileList(
                filterListEnum,
                (Stream<FileListItemDTO>) results.get(0).stream(),
                (Stream<FolderListItemDTO>) results.get(1).stream(),
                ""
        );
    }

    @Override
    public Map<String, List<?>> getListOfMetadataFromPath(List<Path> filePaths, FilterListEnum filterListEnum, String filterCase) throws SQLException {
        logger.debug("Filter by: {} case {}", filterListEnum.name(), filterCase);
        List<List<?>> results = checkAndCollectFilesAndFolders(filePaths);
        return sortAndFilterUtility.filterFileList(
                filterListEnum,
                (Stream<FileListItemDTO>) results.get(0).stream(),
                (Stream<FolderListItemDTO>) results.get(1).stream(),
                filterCase
        );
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
