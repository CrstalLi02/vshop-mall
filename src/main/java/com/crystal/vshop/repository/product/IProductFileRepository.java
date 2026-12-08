package com.crystal.vshop.repository.product;

import com.crystal.vshop.model.product.ProductFileEntity;

import java.util.List;

/**
 * 商品交付物文件repository 接口（product_file 表，domain 定义 infrastructure 实现）
 */
public interface IProductFileRepository {

    /** 保存文件记录（唯一索引 uk_file_no 幂等兜底） */
    void save(ProductFileEntity file);

    /** 按文件业务号查询（EMAIL 建品引用校验 / 下载链路取存储名） */
    ProductFileEntity queryByFileNo(String fileNo);

    /** 分页查询文件资产（管理侧资产库，上传时间倒序） */
    /**
     * 分页查询（keyword 模糊匹配回显名/文件号，可空）
     */
    List<ProductFileEntity> queryPage(int page, int size, String keyword);

    /** 文件资产总数（管理侧分页器） */
    /**
     * 文件资产总数（keyword 口径同 queryPage，可空=全量）
     */
    long count(String keyword);

    /** 更新状态（ENABLE/DISABLE，管理侧停启用） */
    void updateStatus(String fileNo, String status);

    /** 重命名回显名（管理侧维护，不影响磁盘存储名） */
    void updateOriginalName(String fileNo, String originalName);

    /** 删除文件记录（业务服务已做引用保护与介质删除后调用） */
    void deleteByFileNo(String fileNo);

    /** 统计引用该文件的 SKU 数（EMAIL 商品 ext_json fileNo 快照，删除引用保护） */
    long countReference(String fileNo);

}
