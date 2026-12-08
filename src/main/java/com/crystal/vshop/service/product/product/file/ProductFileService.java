package com.crystal.vshop.service.product.product.file;

import com.crystal.vshop.integration.product.IFileStorageAdapter;
import com.crystal.vshop.repository.product.IProductFileRepository;
import com.crystal.vshop.model.product.ProductFileEntity;
import com.crystal.vshop.model.product.ProductFileUploadCommandEntity;
import com.crystal.vshop.service.product.IProductFileService;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

/**
 * 商品交付物文件业务服务实现（EMAIL 文件商品资产，设计文档 §23）
 * <p>
 * 上传 = 存储端口落盘 + product_file 留痕（fileNo 唯一，建品侧经此引用交付物）；
 * 下载取档只查记录不碰介质（介质回读在 trigger 流式响应经 IFileStorageAdapter 完成）。
 */
@Slf4j
@Service
public class ProductFileService implements IProductFileService {

    /** 上传文件大小上限（字节，50MB） */
    private static final long MAX_FILE_SIZE = 50L * 1024 * 1024;

    @Resource
    private IFileStorageAdapter fileStorageAdapter;

    @Resource
    private IProductFileRepository productFileRepository;

    @Override
    public ProductFileEntity upload(ProductFileUploadCommandEntity command) {
        if (command == null || StringUtils.isBlank(command.getOriginalName()) || command.getStream() == null) {
            throw new AppException("0002", "上传文件名或内容为空");
        }
        if (command.getFileSize() != null && command.getFileSize() > MAX_FILE_SIZE) {
            throw new AppException("0002", "文件大小超出上限（50MB）");
        }

        // 文件业务号：F + 日期 + 随机段（建品引用幂等键，唯一索引兜底）
        String fileNo = "F" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        // 存储名：fileNo 保留原始扩展名（防路径穿越，磁盘名不回显）
        String extension = extractExtension(command.getOriginalName());
        String storageName = fileNo + extension;

        fileStorageAdapter.save(storageName, command.getStream());

        ProductFileEntity file = ProductFileEntity.builder()
                .fileNo(fileNo)
                .originalName(command.getOriginalName())
                .storageName(storageName)
                .contentType(command.getContentType())
                .fileSize(command.getFileSize())
                .status("ENABLE")
                .build();
        productFileRepository.save(file);
        log.info("交付物文件上传成功. fileNo={} originalName={} size={}",
                fileNo, command.getOriginalName(), command.getFileSize());
        return file;
    }

    @Override
    public ProductFileEntity queryByFileNo(String fileNo) {
        if (StringUtils.isBlank(fileNo)) {
            return null;
        }
        return productFileRepository.queryByFileNo(fileNo);
    }

    @Override
    public List<ProductFileEntity> queryFilePage(int page, int size, String keyword) {
        return productFileRepository.queryPage(Math.max(page, 1), Math.min(Math.max(size, 1), 100), keyword);
    }

    /**
     * 文件资产总数（keyword 口径与 queryFilePage 一致，管理侧分页器）
     */
    public long countFiles(String keyword) {
        return productFileRepository.count(keyword);
    }

    @Override
    public void rename(String fileNo, String originalName) {
        if (StringUtils.isBlank(fileNo) || StringUtils.isBlank(originalName)) {
            throw new AppException("0002", "文件号或新名称为空");
        }
        String trimmed = originalName.trim();
        if (trimmed.length() > 128) {
            throw new AppException("0002", "文件名过长（≤128 字符）");
        }
        ProductFileEntity file = assertExist(fileNo);
        productFileRepository.updateOriginalName(fileNo, trimmed);
        log.info("交付物文件重命名. fileNo={} {} -> {}", fileNo, file.getOriginalName(), trimmed);
    }

    @Override
    public void updateStatus(String fileNo, String status) {
        if (StringUtils.isBlank(fileNo) || (!"ENABLE".equals(status) && !"DISABLE".equals(status))) {
            throw new AppException("0002", "文件号或状态非法");
        }
        assertExist(fileNo);
        productFileRepository.updateStatus(fileNo, status);
        log.info("交付物文件状态变更. fileNo={} status={}", fileNo, status);
    }

    @Override
    public void delete(String fileNo) {
        if (StringUtils.isBlank(fileNo)) {
            throw new AppException("0002", "文件号为空");
        }
        ProductFileEntity file = assertExist(fileNo);
        // 引用保护：EMAIL 商品 SKU ext_json 快照引用中的文件不可删（订单交付链路依赖）
        long refCount = productFileRepository.countReference(fileNo);
        if (refCount > 0) {
            throw new AppException(ResponseCode.PRODUCT_FILE_IN_USE.getCode(),
                    ResponseCode.PRODUCT_FILE_IN_USE.getInfo() + ": " + refCount + " 个 SKU 引用");
        }
        productFileRepository.deleteByFileNo(fileNo);
        boolean removed = fileStorageAdapter.delete(file.getStorageName());
        log.info("交付物文件删除完成. fileNo={} storageName={} mediaRemoved={}",
                fileNo, file.getStorageName(), removed);
    }

    /** 文件存在性校验（2006） */
    private ProductFileEntity assertExist(String fileNo) {
        ProductFileEntity file = productFileRepository.queryByFileNo(fileNo);
        if (file == null) {
            throw new AppException(ResponseCode.PRODUCT_FILE_NOT_EXIST.getCode(),
                    ResponseCode.PRODUCT_FILE_NOT_EXIST.getInfo() + ": " + fileNo);
        }
        return file;
    }

    /**
     * 提取扩展名（保留下载回显体验，仅允许字母数字 1-10 位，防注入）
     */
    private String extractExtension(String originalName) {
        int idx = originalName.lastIndexOf('.');
        if (idx < 0 || idx == originalName.length() - 1) {
            return ".bin";
        }
        String ext = originalName.substring(idx);
        if (!ext.matches("\\.[a-zA-Z0-9]{1,10}")) {
            return ".bin";
        }
        return ext.toLowerCase();
    }

}
