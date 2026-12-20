package com.example.smart_learning.storage;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface FileStorageService {

    StoredFile store(MultipartFile file, String category);

    ChunkInitResult initChunk(ChunkInitRequest request);

    void saveChunk(String uploadId, int chunkIndex, MultipartFile chunk);

    StoredFile mergeChunks(String uploadId);

    record StoredFile(String url, String originalName, long size) {
    }

    /** sha256：可选的整文件 SHA-256（64 位十六进制），提供时在合并后校验文件完整性 */
    record ChunkInitRequest(String uploadId, String fileName, long fileSize,
                            int chunkSize, String category, String sha256) {
    }

    record ChunkInitResult(String uploadId, int chunkSize, int totalChunks,
                           List<Integer> uploadedChunks) {
    }
}
