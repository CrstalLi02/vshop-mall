package com.crystal.vshop.repository.impl;

import com.crystal.vshop.repository.product.IProductFileRepository;
import com.crystal.vshop.model.product.ProductFileEntity;
import com.crystal.vshop.mapper.ProductFileMapper;
import com.crystal.vshop.mapper.ProductSkuMapper;
import com.crystal.vshop.entity.ProductFilePO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 商品交付物文件repository 实现（product_file）
 */
@Slf4j
@Repository
public class ProductFileRepository implements IProductFileRepository {

    @Resource
    private ProductFileMapper productFileMapper;

    @Resource
    private ProductSkuMapper productSkuMapper;

    @Override
    public void save(ProductFileEntity file) {
        productFileMapper.insert(ProductFilePO.builder()
                .fileNo(file.getFileNo())
                .originalName(file.getOriginalName())
                .storageName(file.getStorageName())
                .contentType(file.getContentType())
                .fileSize(file.getFileSize())
                .status(file.getStatus())
                .build());
    }

    @Override
    public ProductFileEntity queryByFileNo(String fileNo) {
        ProductFilePO po = productFileMapper.queryByFileNo(fileNo);
        if (po == null) {
            return null;
        }
        return ProductFileEntity.builder()
                .id(po.getId())
                .fileNo(po.getFileNo())
                .originalName(po.getOriginalName())
                .storageName(po.getStorageName())
                .contentType(po.getContentType())
                .fileSize(po.getFileSize())
                .status(po.getStatus())
                .createTime(po.getCreateTime())
                .build();
    }

    @Override
    public List<ProductFileEntity> queryPage(int page, int size, String keyword) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return productFileMapper.queryPage((safePage - 1) * safeSize, safeSize, kw).stream()
                .map(this::toEntity)
                .toList();
    }

    @Override
    public long count(String keyword) {
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return productFileMapper.countAll(kw);
    }

    @Override
    public void updateStatus(String fileNo, String status) {
        productFileMapper.updateStatus(fileNo, status);
    }

    @Override
    public void updateOriginalName(String fileNo, String originalName) {
        productFileMapper.updateOriginalName(fileNo, originalName);
    }

    @Override
    public void deleteByFileNo(String fileNo) {
        productFileMapper.deleteByFileNo(fileNo);
    }

    @Override
    public long countReference(String fileNo) {
        return productSkuMapper.countByExtFileNo(fileNo);
    }

    private ProductFileEntity toEntity(ProductFilePO po) {
        if (po == null) {
            return null;
        }
        return ProductFileEntity.builder()
                .id(po.getId())
                .fileNo(po.getFileNo())
                .originalName(po.getOriginalName())
                .storageName(po.getStorageName())
                .contentType(po.getContentType())
                .fileSize(po.getFileSize())
                .status(po.getStatus())
                .createTime(po.getCreateTime())
                .build();
    }

}
