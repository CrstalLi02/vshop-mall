package com.crystal.vshop.model.product;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.InputStream;

/**
 * 文件上传命令对象（管理侧，controller 层组装）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductFileUploadCommandEntity {

    /** 原始文件名（含扩展名，下载时回显） */
    private String originalName;

    /** MIME 类型 */
    private String contentType;

    /** 文件大小（字节） */
    private Long fileSize;

    /** 文件内容流（controller 层透传 multipart 流，存储经 IFileStorageAdapter 收口在 infrastructure） */
    private InputStream stream;

}
