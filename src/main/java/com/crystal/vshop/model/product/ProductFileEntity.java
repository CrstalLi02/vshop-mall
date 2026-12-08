package com.crystal.vshop.model.product;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 商品交付物文件对象（product_file，EMAIL 文件商品资产）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductFileEntity {

    /** 自增主键 */
    private Long id;

    /** 文件业务号（F 号段，唯一，EMAIL 商品 SKU 经此引用） */
    private String fileNo;

    /** 原始文件名（下载时回显） */
    private String originalName;

    /** 存储文件名（磁盘落盘名，含扩展名） */
    private String storageName;

    /** MIME 类型 */
    private String contentType;

    /** 文件大小（字节） */
    private Long fileSize;

    /** 状态：ENABLE/DISABLE */
    private String status;

    /** 创建时间（上传时间） */
    private Date createTime;

}
