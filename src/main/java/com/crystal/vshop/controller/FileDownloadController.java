package com.crystal.vshop.controller;

import com.crystal.vshop.service.flow.IFileDownloadFlowService;
import com.crystal.vshop.model.product.FileDownloadResultEntity;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 交付文件下载入站适配器（邮件链接免登录，令牌即凭证，§23）
 * <p>
 * GET /api/v1/trade/download/{token} —— 白名单放行（AuthTokenInterceptorConfig），
 * 保护逻辑在 flow 层：随机令牌解析 + 订单状态校验（DELIVERED/COMPLETED）+ 文件取档；
 * 本控制器只做流式响应（Content-Disposition 回显原始文件名，存储路径不出响应）；
 * 校验失败（2119）返回文本提示（邮件链接场景无登录态，不走统一 JSON 包装）。
 */
@Slf4j
@RestController
@CrossOrigin
public class FileDownloadController {

    @Resource
    private IFileDownloadFlowService fileDownloadFlowService;

    @GetMapping("/api/v1/trade/download/{token}")
    public ResponseEntity<?> download(@PathVariable("token") String token) {
        try {
            FileDownloadResultEntity result = fileDownloadFlowService.download(token);

            String encodedName = URLEncoder.encode(result.getOriginalName(), StandardCharsets.UTF_8)
                    .replace("+", "%20");
            return ResponseEntity.ok()
                    .contentType(resolveMediaType(result.getContentType()))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename*=UTF-8''" + encodedName)
                    .body(new FileSystemResource(result.getStorageFile()));
        } catch (AppException e) {
            log.warn("交付文件下载校验失败. token={} code={}", token, e.getCode());
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .contentType(new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8))
                    .body(e.getInfo());
        }
    }

    /** MIME 兜底（记录缺失时按二进制流返回） */
    private MediaType resolveMediaType(String contentType) {
        try {
            return contentType == null ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(contentType);
        } catch (Exception e) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }

}
