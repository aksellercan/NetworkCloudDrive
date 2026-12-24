package com.cloud.NetworkCloudDrive.Services;

import com.cloud.NetworkCloudDrive.Models.DTO.FileListItemDTO;
import com.cloud.NetworkCloudDrive.Models.DTO.FolderListItemDTO;
import com.cloud.NetworkCloudDrive.Models.DTO.LocalMetadataDTO;
import com.cloud.NetworkCloudDrive.Models.Enum.FilterListEnum;
import com.cloud.NetworkCloudDrive.Models.Enum.SortListEnum;
import com.cloud.NetworkCloudDrive.Models.FileMetadata;
import com.cloud.NetworkCloudDrive.Models.FolderMetadata;
import com.cloud.NetworkCloudDrive.Persistence.SQLiteDAO;
import com.cloud.NetworkCloudDrive.Repositories.ListRepository;
import com.cloud.NetworkCloudDrive.Security.EncodingUtility;
import com.cloud.NetworkCloudDrive.Sessions.UserSession;
import com.cloud.NetworkCloudDrive.Utilities.FileUtility;
import com.cloud.NetworkCloudDrive.Utilities.PathUtility;
import com.cloud.NetworkCloudDrive.Utilities.SortAndFilterUtility;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.*;
import java.util.stream.Stream;

@Service
public class ListService implements ListRepository {
    private final Logger logger = LoggerFactory.getLogger(ListService.class);
    private final FileUtility fileUtility;
    private final PathUtility pathUtility;
    private final SQLiteDAO sqLiteDAO;
    private final UserSession userSession;
    private final EncodingUtility encodingUtility;
    private final SortAndFilterUtility sortAndFilterUtility;

    public ListService(
            FileUtility fileUtility,
            PathUtility pathUtility,
            SQLiteDAO sqLiteDAO,
            UserSession userSession, EncodingUtility encodingUtility, SortAndFilterUtility sortAndFilterUtility) {
        this.fileUtility = fileUtility;
        this.pathUtility = pathUtility;
        this.sqLiteDAO = sqLiteDAO;
        this.userSession = userSession;
        this.encodingUtility = encodingUtility;
        this.sortAndFilterUtility = sortAndFilterUtility;
    }

    @Override
    public Map<String, ?> listFiles(long folderId, SortListEnum sort, FilterListEnum filter, String filterQuery) throws IOException {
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
//            String[] arrayString = encodingUtility.decodedBase32SplitArray(file.getFileName().toString());
//            long actualFileId = Long.parseLong(arrayString[0]);
            LocalMetadataDTO decode = encodingUtility.returnDecodedBase64WithoutIdentifier(file.getFileName().toString());
            long actualFileId = decode.getId();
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
    public Map<String, ?> collectAllMarked(SortListEnum sort, FilterListEnum filter, String filterQuery) {
        List<List<?>> results = new ArrayList<>();
        results.add(sqLiteDAO.listAllMarkedFiles(userSession.getId(), true));
        results.add(sqLiteDAO.listAllMarkedFolders(userSession.getId(), true));
        return listHandler(sort, filter, filterQuery, results);
    }

    private Map<String, ?> listHandler(SortListEnum sort, FilterListEnum filter, String filterQuery, List<List<?>> results) {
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
        return new TreeMap<>(Map.of(
                "size", Map.of(
                        "total", (results.get(0).size() + results.get(1).size()),
                        "files", results.get(0).size(),
                        "folders", results.get(1).size()),
                "files", results.get(0),
                "folders", results.get(1)));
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
}
