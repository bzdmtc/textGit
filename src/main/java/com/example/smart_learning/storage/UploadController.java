package com.example.smart_learning.storage;

import com.example.smart_learning.common.api.ApiResponse;
import com.example.smart_learning.security.RequiresPriv;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/admin/upload")
public class UploadController {

    private final FileStorageService fileStorageService;

    public UploadController(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    @PostMapping
    @RequiresPriv(module = "file", method = "upload")
    public ApiResponse<FileStorageService.StoredFile> upload(@RequestParam("file") MultipartFile file,
                                                             @RequestParam(defaultValue = "common") String category) {
        return ApiResponse.success(fileStorageService.store(file, category));
    }

    /**
     * 资料分片上传：先初始化/恢复任务，再逐片上传，最后合并。
     */
    @PostMapping("/chunk/init")
    @RequiresPriv(module = "file", method = "upload")
    public ApiResponse<FileStorageService.ChunkInitResult> initChunk(
            @RequestBody FileStorageService.ChunkInitRequest request) {
        return ApiResponse.success(fileStorageService.initChunk(request));
    }

    @PostMapping("/chunk/{uploadId}/{index}")
    @RequiresPriv(module = "file", method = "upload")
    public ApiResponse<Void> uploadChunk(@PathVariable String uploadId,
                                         @PathVariable int index,
                                         @RequestParam("chunk") MultipartFile chunk) {
        fileStorageService.saveChunk(uploadId, index, chunk);
        return ApiResponse.success(null);
    }

    @PostMapping("/chunk/{uploadId}/merge")
    @RequiresPriv(module = "file", method = "upload")
    public ApiResponse<FileStorageService.StoredFile> mergeChunks(@PathVariable String uploadId) {
        return ApiResponse.success(fileStorageService.mergeChunks(uploadId));
    }
}
