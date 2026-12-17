package com.cloud.NetworkCloudDrive.Controllers.Filesystem.List;

import com.cloud.NetworkCloudDrive.Models.Enum.FilterListEnum;
import com.cloud.NetworkCloudDrive.Models.Enum.SortListEnum;
import com.cloud.NetworkCloudDrive.Repositories.ListRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping(value = "filesystem/list")
public class ListController {
    private final ListRepository listRepository;

    public ListController(ListRepository listRepository) {
        this.listRepository = listRepository;
    }

    //Replaces old endpoints
    @GetMapping(version = "2.0")
    public @ResponseBody ResponseEntity<?> listFiles(
            @RequestParam long folder_id,
            @RequestParam(required = false) SortListEnum sort,
            @RequestParam(required = false) FilterListEnum filter,
            @RequestParam(required = false) String filterQuery) throws IOException {
        return ResponseEntity.ok().body(listRepository.listFiles(folder_id, sort, filter, filterQuery));
    }
}
