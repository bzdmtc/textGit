package com.example.smart_learning.storage;

import com.example.smart_learning.common.error.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 验证文件安全校验：魔数（扩展名伪装）、分片整体 SHA-256、路径穿越。 */
class LocalFileStorageSecurityTest {

    private static final byte[] PNG_HEAD = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};

    @TempDir
    Path tempDir;

    private LocalFileStorage newStorage() {
        return new LocalFileStorage(tempDir.resolve("uploads").toString());
    }

    @Test
    void rejectsFakeExtensionByMagicNumber() {
        LocalFileStorage storage = newStorage();
        MockMultipartFile fake = new MockMultipartFile("file", "shell.png", "image/png",
                "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8));
        BusinessException error = assertThrows(BusinessException.class, () -> storage.store(fake, "common"));
        assertTrue(error.getMessage().contains("文件内容与扩展名不符"));

        MockMultipartFile real = new MockMultipartFile("file", "logo.png", "image/png",
                concat(PNG_HEAD, "rest-of-png".getBytes(StandardCharsets.UTF_8)));
        FileStorageService.StoredFile stored = storage.store(real, "common");
        assertTrue(stored.url().endsWith(".png"));
    }

    @Test
    void textFilesWithoutMagicAreStillAllowed() {
        LocalFileStorage storage = newStorage();
        MockMultipartFile txt = new MockMultipartFile("file", "note.txt", "text/plain",
                "hello".getBytes(StandardCharsets.UTF_8));
        assertDoesNotThrow(() -> storage.store(txt, "common"));
    }

    @Test
    void chunkMergeVerifiesOverallSha256WhenProvided() throws Exception {
        LocalFileStorage storage = newStorage();
        byte[] content = new byte[300 * 1024];
        for (int i = 0; i < content.length; i++) {
            content[i] = (byte) (i % 251);
        }

        // 1) 声明的 sha256 与实际内容不符 → 合并失败，不产生最终文件
        var badInit = storage.initChunk(new FileStorageService.ChunkInitRequest(
                null, "bad.png", content.length, 300 * 1024, "common", "0".repeat(64)));
        storage.saveChunk(badInit.uploadId(), 0,
                new MockMultipartFile("chunk", "0.part", null, content));
        BusinessException bad = assertThrows(BusinessException.class,
                () -> storage.mergeChunks(badInit.uploadId()));
        assertTrue(bad.getMessage().contains("完整性"));

        // 2) 正确 sha256 + 合法 PNG 文件头 → 合并成功
        byte[] png = concat(PNG_HEAD, content);
        String pngSha = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(png));
        var init = storage.initChunk(new FileStorageService.ChunkInitRequest(
                null, "ok.png", png.length, 300 * 1024, "common", pngSha));
        storage.saveChunk(init.uploadId(), 0, new MockMultipartFile("chunk", "0.part", null,
                Arrays.copyOfRange(png, 0, 300 * 1024)));
        storage.saveChunk(init.uploadId(), 1, new MockMultipartFile("chunk", "1.part", null,
                Arrays.copyOfRange(png, 300 * 1024, png.length)));
        FileStorageService.StoredFile merged = storage.mergeChunks(init.uploadId());
        assertTrue(merged.url().endsWith(".png"));
        assertTrue(Files.exists(tempDir.resolve(merged.url().replaceFirst("^/uploads/", "uploads/"))));
    }

    @Test
    void rejectsInvalidUploadIdTraversal() {
        LocalFileStorage storage = newStorage();
        var req = new FileStorageService.ChunkInitRequest(
                "../../etc", "a.png", 1024, 256 * 1024, "common", null);
        assertThrows(BusinessException.class, () -> storage.initChunk(req));
    }

    private static byte[] concat(byte[] a, byte[] b) {
        byte[] out = new byte[a.length + b.length];
        System.arraycopy(a, 0, out, 0, a.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }
}
