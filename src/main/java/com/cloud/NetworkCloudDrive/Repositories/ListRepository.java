package com.cloud.NetworkCloudDrive.Repositories;

import com.cloud.NetworkCloudDrive.Models.DTO.FileListItemDTO;
import com.cloud.NetworkCloudDrive.Models.Enum.FilterListEnum;
import com.cloud.NetworkCloudDrive.Models.Enum.SortListEnum;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

@Repository
public interface ListRepository {

    Map<String, List<?>> listFiles(long folderId, SortListEnum sort, FilterListEnum filter, String filterQuery) throws IOException;

    Map<String, List<?>> collectAllRecents();

    Map<String, List<?>> collectAllRecents(Integer page, Integer size);

    Map<String, List<?>> collectAllMarked(SortListEnum sort, FilterListEnum filter, String filterQuery);

    Map<String, List<?>> collectAllMarkedPageable(Pageable pageable);

    Map<String, List<?>> collectAllRecentsPageable(Pageable pageable);

    List<FileListItemDTO> getRecentFilesPageable(Pageable pageable);

    List<?> getRecentFoldersPageable(Pageable pageable);

    Map<String, List<?>> getListOfMetadataFromPath(List<Path> filePaths) throws SQLException;

    Map<String, List<?>> getListOfMetadataFromPath(List<Path> filePaths, SortListEnum sortListEnum) throws SQLException;

    Map<String, List<?>> getListOfMetadataFromPath(List<Path> filePaths, FilterListEnum filterListEnum) throws SQLException;

    Map<String, List<?>> getListOfMetadataFromPath(List<Path> filePaths, FilterListEnum filterListEnum, String filterCase) throws SQLException;
}
