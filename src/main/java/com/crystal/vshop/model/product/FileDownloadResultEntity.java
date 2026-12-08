package com.crystal.vshop.model.product;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.File;

/**
 * 交付文件下载结果对象（case 编排产出，trigger 流式响应）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FileDownloadResultEntity {

    /** 交付订单号（留痕） */
    private String orderNo;

    /** 文件业务号 */
    private String fileNo;

    /** 原始文件名（Content-Disposition 回显） */
    private String originalName;

    /** MIME 类型 */
    private String contentType;

    /** 文件大小（字节） */
    private Long fileSize;

    /** 磁盘文件引用（controller 层流式写出，存储路径不出现在响应） */
    private File storageFile;

}
