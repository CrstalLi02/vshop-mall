package com.crystal.vshop.integration.product;

import java.io.File;
import java.io.InputStream;

/**
 * 文件存储适配层端口（domain 定义，infrastructure 实现）
 * <p>
 * 存储介质（本地磁盘/OSS）对业务透明；上传由 ProductFileService 编排，
 * 下载侧仅回读磁盘文件（路径不进响应，防止暴露存储布局）。
 */
public interface IFileStorageAdapter {

    /**
     * 保存文件到存储介质
     *
     * @param storageName 存储文件名（含扩展名，由业务服务按 fileNo 生成）
     * @param stream      文件内容流
     * @return 存储相对路径（落库留痕）
     */
    String save(String storageName, InputStream stream);

    /**
     * 读取已存文件（流式下载用）
     *
     * @param storageName 存储文件名
     * @return 磁盘文件引用；不存在返回 null
     */
    File read(String storageName);

    /**
     * 删除存储介质上的文件（资产管理删除动作）
     *
     * @param storageName 存储文件名
     * @return true=已删除；false=文件不存在（视为删除成功语义由业务服务裁定）
     */
    boolean delete(String storageName);

}
