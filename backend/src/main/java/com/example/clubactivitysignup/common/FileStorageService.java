package com.example.clubactivitysignup.common;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 安全文件存储：大小 → 扩展名 → MIME → magic bytes 四重校验，UUID 重命名后落盘。
 * <p>默认目录 ./storage/uploads，不允许落在 target/dist/node_modules/static 或源码目录。</p>
 */
@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);

    private static final byte[] PNG_MAGIC = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
    private static final byte[] JPG_MAGIC = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};

    @Value("${app.storage.dir:}")
    private String storageDir;

    @Value("${app.storage.max-bytes:1048576}")
    private long maxBytes;

    @Value("${app.storage.allowed-exts:jpg,jpeg,png}")
    private String allowedExts;

    @Value("${app.storage.allowed-mime:image/jpeg,image/png}")
    private String allowedMime;

    private Path root;
    private Set<String> extSet;
    private Set<String> mimeSet;

    @PostConstruct
    void init() {
        this.root = Paths.get(StoragePaths.resolve(storageDir)).toAbsolutePath().normalize();
        this.extSet = Arrays.stream(allowedExts.split(","))
                .map(s -> s.trim().toLowerCase(Locale.ROOT))
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
        this.mimeSet = Arrays.stream(allowedMime.split(","))
                .map(s -> s.trim().toLowerCase(Locale.ROOT))
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toUnmodifiableSet());

        String normalized = root.toString().replace('\\', '/').toLowerCase(Locale.ROOT);
        for (String banned : new String[]{"target", "dist", "node_modules", "static", "src/main/java", "src/main/resources"}) {
            if (normalized.contains("/" + banned + "/") || normalized.endsWith("/" + banned)) {
                throw new IllegalStateException("上传目录不能位于 " + banned + " 下");
            }
        }
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new IllegalStateException("上传目录创建失败", e);
        }
        log.info("文件存储目录已初始化: {}", root);
    }

    /**
     * 校验并保存文件，返回 UUID 文件名。
     */
    public String store(MultipartFile file) {
        String original = file == null ? "" : file.getOriginalFilename();
        long size = file == null ? 0 : file.getSize();
        String ext = extensionOf(original);

        if (file == null || file.isEmpty()) {
            fail(original, size, "文件为空");
        }
        if (size > maxBytes) {
            fail(original, size, "文件超过大小上限");
        }
        if (!extSet.contains(ext)) {
            fail(original, size, "扩展名不在白名单");
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (!mimeSet.contains(contentType)) {
            fail(original, size, "MIME 类型不在白名单");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BizException(400, "图片读取失败");
        }
        byte[] header = java.util.Arrays.copyOf(bytes, Math.min(8, bytes.length));
        if (!magicMatches(ext, header)) {
            fail(original, size, "magic bytes 不匹配");
        }
        // magic 只能证明“像图片”，再解码一次才能挡住伪造头部的文件
        try {
            if (javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(bytes)) == null) {
                fail(original, size, "不是有效的图片文件");
            }
        } catch (IOException e) {
            fail(original, size, "不是有效的图片文件");
        }

        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        try {
            Files.write(root.resolve(storedName), bytes);
        } catch (IOException e) {
            fail(original, size, "写盘失败");
        }
        log.info("上传摘要: 文件名={}, 大小={}B, 校验=PASS", original, size);
        return storedName;
    }

    /** 删除已落盘的文件：只按本目录内的 UUID 文件名删除，校验路径防穿越。 */
    public void delete(String storedName) {
        if (storedName == null || storedName.isBlank()) return;
        Path target = root.resolve(storedName).normalize();
        if (!target.startsWith(root)) {
            throw new BizException(400, "非法文件名");
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            log.warn("删除文件失败: {}", storedName, e);
        }
    }

    private void fail(String original, long size, String reason) {
        log.warn("上传摘要: 文件名={}, 大小={}B, 校验=FAIL({})", original, size, reason);
        throw new BizException(400, "图片上传失败：" + reason);
    }

    private String extensionOf(String original) {
        int dot = original == null ? -1 : original.lastIndexOf('.');
        if (dot < 0 || dot == original.length() - 1) {
            return "";
        }
        return original.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private byte[] readHeader(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return in.readNBytes(8);
        } catch (IOException e) {
            throw new BizException(400, "图片读取失败");
        }
    }

    private boolean magicMatches(String ext, byte[] header) {
        if ("png".equals(ext)) {
            return startsWith(header, PNG_MAGIC);
        }
        if ("jpg".equals(ext) || "jpeg".equals(ext)) {
            return startsWith(header, JPG_MAGIC);
        }
        return false;
    }

    private boolean startsWith(byte[] data, byte[] prefix) {
        if (data == null || data.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }
}
