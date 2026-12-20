package com.example.smart_learning.storage;

import com.example.smart_learning.common.error.BusinessException;
import com.example.smart_learning.common.error.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@Service
public class LocalFileStorage implements FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "jpg", "jpeg", "png", "webp", "gif", "svg", "pdf", "mp4", "zip", "txt",
            "doc", "docx", "ppt", "pptx", "xls", "xlsx");
    private static final Set<String> ALLOWED_CATEGORIES = Set.of(
            "course", "avatar", "article", "material", "banner", "common");
    private static final Pattern SHA256_PATTERN = Pattern.compile("^[0-9a-fA-F]{64}$");
    private static final String META_FILE = "meta.properties";
    private static final int MIN_CHUNK_SIZE = 256 * 1024;
    private static final int MAX_CHUNK_SIZE = 16 * 1024 * 1024;
    private static final long MAX_CHUNKS = 100_000L;

    private final Path root;
    private final Path chunksRoot;

    public LocalFileStorage(@Value("${app.upload.dir:./uploads}") String uploadDir) {
        this.root = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.chunksRoot = this.root.resolveSibling(this.root.getFileName() + "-chunks").normalize();
    }

    @Override
    public StoredFile store(MultipartFile file, String category) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文件不能为空");
        }
        String safeCategory = validateCategory(category);
        String originalName = validateOriginalName(file.getOriginalFilename());
        String extension = extensionOf(originalName);
        // 魔数校验：读文件头确认真实类型与扩展名一致（防改扩展名伪装）
        validateMagic(file, extension);
        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        Path directory = root.resolve(safeCategory).normalize();
        Path target = directory.resolve(storedName).normalize();
        if (!target.startsWith(root)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "非法文件路径");
        }
        try {
            Files.createDirectories(directory);
            file.transferTo(target);
        } catch (IOException ex) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "文件保存失败");
        }
        return new StoredFile("/uploads/" + safeCategory + "/" + storedName, originalName, file.getSize());
    }

    @Override
    public synchronized ChunkInitResult initChunk(ChunkInitRequest request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "分片参数不能为空");
        }
        String safeCategory = validateCategory(request.category());
        String originalName = validateOriginalName(request.fileName());
        String extension = extensionOf(originalName);
        String sha256 = normalizeSha256(request.sha256());
        long fileSize = request.fileSize();
        if (fileSize <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文件大小必须大于 0");
        }
        int chunkSize = request.chunkSize();
        if (chunkSize < MIN_CHUNK_SIZE || chunkSize > MAX_CHUNK_SIZE) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "分片大小必须在 256KB 到 16MB 之间");
        }
        long totalLong = (fileSize + chunkSize - 1) / chunkSize;
        if (totalLong > MAX_CHUNKS) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "分片数量过多");
        }
        int totalChunks = (int) totalLong;

        String uploadId = normalizeUploadId(request.uploadId());
        if (uploadId == null) {
            uploadId = UUID.randomUUID().toString().replace("-", "");
        }
        Path directory = chunkDirectory(uploadId);
        Path meta = directory.resolve(META_FILE);

        if (Files.exists(meta)) {
            ChunkMeta existing = readMeta(meta);
            if (!existing.fileName().equals(originalName)
                    || existing.fileSize() != fileSize
                    || existing.chunkSize() != chunkSize
                    || !existing.category().equals(safeCategory)
                    || !Objects.equals(existing.sha256(), sha256)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "分片任务与文件不匹配");
            }
            return new ChunkInitResult(uploadId, chunkSize, totalChunks,
                    uploadedChunks(directory, totalChunks, chunkSize, fileSize));
        }

        ChunkMeta metaValue = new ChunkMeta(originalName, fileSize, chunkSize, totalChunks, safeCategory, sha256);
        try {
            Files.createDirectories(directory);
            writeMeta(meta, metaValue);
        } catch (IOException ex) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "初始化分片任务失败");
        }
        return new ChunkInitResult(uploadId, chunkSize, totalChunks, List.of());
    }

    @Override
    public synchronized void saveChunk(String uploadId, int chunkIndex, MultipartFile chunk) {
        if (chunk == null || chunk.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "分片内容不能为空");
        }
        String safeUploadId = normalizeUploadId(uploadId);
        if (safeUploadId == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "无效的上传任务");
        }
        Path directory = chunkDirectory(safeUploadId);
        ChunkMeta meta = readMeta(directory.resolve(META_FILE));
        if (chunkIndex < 0 || chunkIndex >= meta.totalChunks()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "分片编号超出范围");
        }
        long expectedSize = expectedChunkSize(meta, chunkIndex);
        if (chunk.getSize() != expectedSize) {
            throw new BusinessException(ErrorCode.BAD_REQUEST,
                    "分片大小不正确，期望 " + expectedSize + " 字节");
        }
        try {
            Files.copy(chunk.getInputStream(), directory.resolve(chunkIndex + ".part"),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "分片保存失败");
        }
    }

    @Override
    public synchronized StoredFile mergeChunks(String uploadId) {
        String safeUploadId = normalizeUploadId(uploadId);
        if (safeUploadId == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "无效的上传任务");
        }
        Path directory = chunkDirectory(safeUploadId);
        ChunkMeta meta = readMeta(directory.resolve(META_FILE));
        try {
            for (int i = 0; i < meta.totalChunks(); i++) {
                Path part = directory.resolve(i + ".part");
                if (!Files.exists(part) || Files.size(part) != expectedChunkSize(meta, i)) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "还有分片未上传，不能合并");
                }
            }
        } catch (IOException ex) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "读取分片信息失败");
        }

        String extension = extensionOf(meta.fileName());
        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        Path targetDirectory = root.resolve(meta.category()).normalize();
        Path target = targetDirectory.resolve(storedName).normalize();
        if (!target.startsWith(root)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "非法文件路径");
        }

        try {
            Files.createDirectories(targetDirectory);
            try (OutputStream out = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW)) {
                for (int i = 0; i < meta.totalChunks(); i++) {
                    try (InputStream in = Files.newInputStream(directory.resolve(i + ".part"))) {
                        in.transferTo(out);
                    }
                }
            }
            if (Files.size(target) != meta.fileSize()) {
                Files.deleteIfExists(target);
                throw new BusinessException(ErrorCode.INTERNAL_ERROR, "合并后的文件大小不正确");
            }
            // 客户端在 init 时提供了整文件 SHA-256 的话，合并后校验传输完整性
            if (meta.sha256() != null && !meta.sha256().equalsIgnoreCase(sha256Of(target))) {
                Files.deleteIfExists(target);
                throw new BusinessException(ErrorCode.BAD_REQUEST, "文件完整性校验失败");
            }
            // 合并后同样做魔数校验，防止改扩展名把伪装文件上传成功
            validateMagicOfFile(target, extension);
            deleteDirectory(directory);
            return new StoredFile("/uploads/" + meta.category() + "/" + storedName,
                    meta.fileName(), meta.fileSize());
        } catch (BusinessException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "分片合并失败");
        }
    }

    private List<Integer> uploadedChunks(Path directory, int totalChunks, int chunkSize, long fileSize) {
        List<Integer> result = new ArrayList<>();
        for (int i = 0; i < totalChunks; i++) {
            Path part = directory.resolve(i + ".part");
            long expected = i < totalChunks - 1 ? chunkSize : fileSize - (long) chunkSize * (totalChunks - 1);
            try {
                if (Files.exists(part) && Files.size(part) == expected) {
                    result.add(i);
                }
            } catch (IOException ignored) {
                // An unreadable part is treated as missing; the client will upload it again.
            }
        }
        return result;
    }

    private long expectedChunkSize(ChunkMeta meta, int index) {
        return index < meta.totalChunks() - 1
                ? meta.chunkSize()
                : meta.fileSize() - (long) meta.chunkSize() * (meta.totalChunks() - 1);
    }

    private ChunkMeta readMeta(Path metaFile) {
        if (!Files.exists(metaFile)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "上传任务不存在或已过期");
        }
        try (InputStream in = Files.newInputStream(metaFile)) {
            Properties props = new Properties();
            props.load(in);
            return new ChunkMeta(
                    props.getProperty("fileName", "file"),
                    Long.parseLong(props.getProperty("fileSize", "0")),
                    Integer.parseInt(props.getProperty("chunkSize", "0")),
                    Integer.parseInt(props.getProperty("totalChunks", "0")),
                    props.getProperty("category", "common"),
                    blankToNull(props.getProperty("sha256")));
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "分片任务信息损坏");
        }
    }

    private void writeMeta(Path metaFile, ChunkMeta meta) throws IOException {
        Properties props = new Properties();
        props.setProperty("fileName", meta.fileName());
        props.setProperty("fileSize", String.valueOf(meta.fileSize()));
        props.setProperty("chunkSize", String.valueOf(meta.chunkSize()));
        props.setProperty("totalChunks", String.valueOf(meta.totalChunks()));
        props.setProperty("category", meta.category());
        if (meta.sha256() != null) {
            props.setProperty("sha256", meta.sha256());
        }
        try (OutputStream out = Files.newOutputStream(metaFile, StandardOpenOption.CREATE_NEW)) {
            props.store(out, "chunk upload metadata");
        }
    }

    private String normalizeUploadId(String uploadId) {
        if (!StringUtils.hasText(uploadId)) {
            return null;
        }
        try {
            String value = uploadId.trim();
            if (value.matches("[0-9a-fA-F]{32}")) {
                value = value.replaceFirst("(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5");
            }
            UUID uuid = UUID.fromString(value);
            return uuid.toString().replace("-", "");
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "上传任务编号格式不正确");
        }
    }

    private Path chunkDirectory(String uploadId) {
        Path directory = chunksRoot.resolve(uploadId).normalize();
        if (!directory.startsWith(chunksRoot)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "非法上传任务路径");
        }
        return directory;
    }

    private String validateCategory(String category) {
        String safeCategory = category == null || category.isBlank() ? "common" : category.trim();
        if (!ALLOWED_CATEGORIES.contains(safeCategory)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的上传分类");
        }
        return safeCategory;
    }

    private String validateOriginalName(String rawName) {
        String originalName = StringUtils.cleanPath(rawName == null ? "file" : rawName);
        if (!ALLOWED_EXTENSIONS.contains(extensionOf(originalName))) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的文件类型");
        }
        return originalName;
    }

    private String extensionOf(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    // ---------------------------------------------------------------------
    // 文件安全校验：魔数（文件头）与整文件哈希
    // ---------------------------------------------------------------------

    /** 文本类文件（svg/txt）没有固定魔数，跳过头部校验 */
    private static boolean hasMagic(String extension) {
        return !"svg".equals(extension) && !"txt".equals(extension);
    }

    private static void validateMagic(MultipartFile file, String extension) {
        if (!hasMagic(extension)) {
            return;
        }
        try (InputStream in = file.getInputStream()) {
            if (!magicMatches(extension, in.readNBytes(12))) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "文件内容与扩展名不符");
            }
        } catch (IOException ex) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "读取文件失败");
        }
    }

    private static void validateMagicOfFile(Path file, String extension) {
        if (!hasMagic(extension)) {
            return;
        }
        try (InputStream in = Files.newInputStream(file)) {
            if (!magicMatches(extension, in.readNBytes(12))) {
                Files.deleteIfExists(file);
                throw new BusinessException(ErrorCode.BAD_REQUEST, "文件内容与扩展名不符");
            }
        } catch (IOException ex) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "读取文件失败");
        }
    }

    /** 真实文件头是否与扩展名匹配（head 为文件开头最多 12 个字节） */
    private static boolean magicMatches(String extension, byte[] head) {
        return switch (extension) {
            case "jpg", "jpeg" -> startsWith(head, 0, 0xFF, 0xD8, 0xFF);
            case "png" -> startsWith(head, 0, 0x89, 0x50, 0x4E, 0x47);
            case "gif" -> startsWith(head, 0, 0x47, 0x49, 0x46, 0x38);
            case "pdf" -> startsWith(head, 0, 0x25, 0x50, 0x44, 0x46);
            case "zip", "docx", "xlsx", "pptx" -> startsWith(head, 0, 0x50, 0x4B, 0x03, 0x04);
            case "webp" -> startsWith(head, 0, 0x52, 0x49, 0x46, 0x46)
                    && startsWith(head, 8, 0x57, 0x45, 0x42, 0x50);
            case "mp4" -> startsWith(head, 4, 0x66, 0x74, 0x79, 0x70);
            default -> false;
        };
    }

    private static boolean startsWith(byte[] head, int offset, int... magic) {
        if (head.length < offset + magic.length) {
            return false;
        }
        for (int i = 0; i < magic.length; i++) {
            if ((head[offset + i] & 0xFF) != magic[i]) {
                return false;
            }
        }
        return true;
    }

    /** 流式计算文件 SHA-256（十六进制小写），不把整个文件读进内存 */
    private static String sha256Of(Path file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream in = Files.newInputStream(file)) {
                byte[] buffer = new byte[8192];
                int n;
                while ((n = in.read(buffer)) != -1) {
                    digest.update(buffer, 0, n);
                }
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static String normalizeSha256(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.trim().toLowerCase(Locale.ROOT);
        if (!SHA256_PATTERN.matcher(value).matches()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "sha256 必须是 64 位十六进制字符串");
        }
        return value;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void deleteDirectory(Path directory) {
        if (!Files.exists(directory)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(directory)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                    // Best-effort cleanup; merged file has already been written.
                }
            });
        } catch (IOException ignored) {
            // Ignore cleanup failure.
        }
    }

    private record ChunkMeta(String fileName, long fileSize, int chunkSize, int totalChunks,
                             String category, String sha256) {
    }
}
