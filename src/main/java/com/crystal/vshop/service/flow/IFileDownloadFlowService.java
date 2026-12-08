package com.crystal.vshop.service.flow;

import com.crystal.vshop.model.product.FileDownloadResultEntity;

/**
 * 交付文件下载流程服务接口（邮件链接免登录下载，令牌即凭证，§23）
 */
public interface IFileDownloadFlowService {

    /**
     * 令牌下载校验：token 解析 → 订单状态校验（DELIVERED/COMPLETED）→ 文件取档
     *
     * @param token 交付邮件下载令牌
     * @return 下载结果（文件引用 + 回显名/类型）；校验失败抛 AppException（2119）
     */
    FileDownloadResultEntity download(String token);

}
