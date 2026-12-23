package com.example.clubactivitysignup.common;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 上传目录解析：优先使用显式配置（如 CLUB_STORAGE_DIR），
 * 否则自动定位项目根目录下的 storage/uploads，避免从项目根目录启动和从 backend 启动落到两个目录。
 */
public final class StoragePaths {

    private StoragePaths() {
    }

    public static String resolve(String configured) {
        if (configured != null && !configured.isBlank()) {
            return configured.trim();
        }
        Path dir = Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
        for (int i = 0; i < 4 && dir != null; i++) {
            if (Files.isDirectory(dir.resolve("frontend")) && Files.isDirectory(dir.resolve("backend"))) {
                return dir.resolve("storage").resolve("uploads").toString();
            }
            dir = dir.getParent();
        }
        return Paths.get(System.getProperty("user.dir", "."), "storage", "uploads")
                .toAbsolutePath().normalize().toString();
    }
}
