package com.crystal.vshop.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 商品交付物文件持久化对象（product_file，EMAIL 文件商品资产 §23）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductFilePO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 文件业务号（F 号段，唯一） */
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

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

}
