package com.crystal.vshop.service.product;

import com.crystal.vshop.model.product.ProductFileEntity;
import com.crystal.vshop.model.product.ProductFileUploadCommandEntity;

import java.util.List;

/**
 * 商品交付物文件业务服务（管理侧上传 + 下载链路取档）
 */
public interface IProductFileService {

    /**
     * 上传交付物文件（管理后台）：存储介质落盘 + product_file 留痕
     *
     * @param command 上传命令（原始文件名/类型/大小/内容流）
     * @return 文件对象（fileNo 供 EMAIL 商品建品引用）
     */
    ProductFileEntity upload(ProductFileUploadCommandEntity command);

    /**
     * 按文件业务号查询（建品引用校验 / 下载链路取存储名）
     */
    ProductFileEntity queryByFileNo(String fileNo);

    /**
     * 分页查询文件资产（管理侧资产库，上传时间倒序）
     */
    /**
     * 分页查询（keyword 模糊匹配回显名/文件号，可空）
     */
    List<ProductFileEntity> queryFilePage(int page, int size, String keyword);

    /**
     * 文件资产总数（keyword 口径同 queryFilePage，管理侧分页器）
     */
    long countFiles(String keyword);

    /**
     * 重命名回显名（管理侧维护；磁盘存储名不变，历史下载与邮件模板快照不受影响）
     */
    void rename(String fileNo, String originalName);

    /**
     * 停用/启用（DISABLE 阻断新商品建品引用，已售订单下载不受影响）
     */
    void updateStatus(String fileNo, String status);

    /**
     * 删除资产（引用保护：被任何 SKU ext_json fileNo 引用则拒绝 2007；
     * 通过后删记录 + 删存储介质文件）
     */
    void delete(String fileNo);

}
