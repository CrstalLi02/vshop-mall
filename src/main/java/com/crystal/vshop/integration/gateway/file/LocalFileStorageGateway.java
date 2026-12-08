package com.crystal.vshop.integration.gateway.file;

import com.crystal.vshop.integration.product.IFileStorageAdapter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 本地磁盘文件存储网关（product 域 IFileStorageAdapter 实现，§23）
 * <p>
 * 存储目录 trade.file.upload-dir（默认 ./data/files，相对应用运行目录）；
 * 磁盘名由业务服务按 fileNo 生成（无路径穿越风险），存储相对路径仅留痕不回显。
 */
@Slf4j
@Component
public class LocalFileStorageGateway implements IFileStorageAdapter {

    @Value("${trade.file.upload-dir:./data/files}")
    private String uploadDir;

    @Override
    public String save(String storageName, InputStream stream) {
        try {
            Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            Path target = dir.resolve(storageName).normalize();
            // 落盘路径必须仍在存储目录内（防文件名注入逃逸）
            if (!target.startsWith(dir)) {
                throw new IllegalStateException("存储文件名非法: " + storageName);
            }
            try (FileOutputStream out = new FileOutputStream(target.toFile())) {
                stream.transferTo(out);
            }
            log.info("交付物文件落盘完成. storageName={} dir={}", storageName, dir);
            return target.toString();
        } catch (Exception e) {
            throw new IllegalStateException("文件保存失败: " + storageName, e);
        }
    }

    @Override
    public File read(String storageName) {
        Path target = Paths.get(uploadDir).toAbsolutePath().normalize().resolve(storageName).normalize();
        if (!target.startsWith(Paths.get(uploadDir).toAbsolutePath().normalize())) {
            throw new IllegalStateException("存储文件名非法: " + storageName);
        }
        File file = target.toFile();
        return file.exists() ? file : null;
    }

    @Override
    public boolean delete(String storageName) {
        Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path target = dir.resolve(storageName).normalize();
        if (!target.startsWith(dir)) {
            throw new IllegalStateException("存储文件名非法: " + storageName);
        }
        try {
            return Files.deleteIfExists(target);
        } catch (Exception e) {
            throw new IllegalStateException("文件删除失败: " + storageName, e);
        }
    }

}
