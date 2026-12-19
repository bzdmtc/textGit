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

    record ChunkInitRequest(String uploadId, String fileName, long fileSize,
                            int chunkSize, String category) {
    }

    record ChunkInitResult(String uploadId, int chunkSize, int totalChunks,
                           List<Integer> uploadedChunks) {
    }
}
