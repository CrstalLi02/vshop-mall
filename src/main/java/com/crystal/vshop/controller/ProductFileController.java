package com.crystal.vshop.controller;

import com.crystal.vshop.common.response.PageResult;
import com.crystal.vshop.common.response.Response;
import com.crystal.vshop.model.product.ProductFileEntity;
import com.crystal.vshop.model.product.ProductFileUploadCommandEntity;
import com.crystal.vshop.service.product.IProductFileService;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 商品交付物文件入站适配器（管理侧，§23）
 * <p>
 * 职责：multipart 参数校验 → 直调商品域文件服务（轻量单域能力）→ 包装 Response。
 * 上传需登录态（不在白名单）；EMAIL 商品建品经 fileNo 引用交付物。
 */
@Slf4j
@RestController
@CrossOrigin
@RequestMapping("/api/v1/product/file")
public class ProductFileController {

    @Resource
    private IProductFileService productFileService;

    /**
     * 上传交付物文件（管理后台，EMAIL 文件商品建品前置步骤）
     * <p>
     * 调试：curl -F "file=@demo.pdf" -H "Authorization: Bearer $TOKEN" .../api/v1/product/file/upload
     */
    @PostMapping("/upload")
    public Response<ProductFileEntity> upload(@RequestParam("file") MultipartFile file) {
        try {
            if (file == null || file.isEmpty()) {
                throw new AppException("0002", "上传文件为空");
            }
            log.info("交付物文件上传. originalName={} size={}", file.getOriginalFilename(), file.getSize());

            ProductFileEntity entity = productFileService.upload(ProductFileUploadCommandEntity.builder()
                    .originalName(file.getOriginalFilename())
                    .contentType(file.getContentType())
                    .fileSize(file.getSize())
                    .stream(file.getInputStream())
                    .build());

            return Response.<ProductFileEntity>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(entity)
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 分页查询文件资产（管理侧资产库，上传时间倒序）
     * <p>
     * 调试：curl -H "Authorization: Bearer $TOKEN" .../api/v1/product/file/list?page=1&size=20
     */
    @GetMapping("/list")
    public Response<PageResult<ProductFileEntity>> list(@RequestParam(value = "page", defaultValue = "1") int page,
                                                        @RequestParam(value = "size", defaultValue = "20") int size,
                                                        @RequestParam(value = "keyword", required = false) String keyword) {
        try {
            List<ProductFileEntity> files = productFileService.queryFilePage(page, size, keyword);
            PageResult<ProductFileEntity> pageResult = PageResult.<ProductFileEntity>builder()
                    .list(files)
                    .total(productFileService.countFiles(keyword))
                    .page(Math.max(page, 1))
                    .size(size)
                    .build();
            return Response.<PageResult<ProductFileEntity>>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(pageResult)
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 重命名文件回显名（管理侧维护；磁盘存储名不变，历史交付不受影响）
     * <p>
     * 调试：curl -X POST -H "Authorization: Bearer $TOKEN" ".../api/v1/product/file/rename?fileNo=Fxxx&name=新名称.pdf"
     */
    @PostMapping("/rename")
    public Response<Boolean> rename(@RequestParam("fileNo") String fileNo,
                                    @RequestParam("name") String name) {
        try {
            productFileService.rename(fileNo, name);
            return buildSuccess();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 停用/启用文件资产（DISABLE 阻断新商品建品引用，已售订单下载不受影响）
     * <p>
     * 调试：curl -X POST -H "Authorization: Bearer $TOKEN" ".../api/v1/product/file/status?fileNo=Fxxx&status=DISABLE"
     */
    @PostMapping("/status")
    public Response<Boolean> updateStatus(@RequestParam("fileNo") String fileNo,
                                          @RequestParam("status") String status) {
        try {
            productFileService.updateStatus(fileNo, status);
            return buildSuccess();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 删除文件资产（引用保护：被任何商品 SKU 引用拒绝 2007；通过后删记录+介质文件）
     * <p>
     * 调试：curl -X POST -H "Authorization: Bearer $TOKEN" ".../api/v1/product/file/delete?fileNo=Fxxx"
     */
    @PostMapping("/delete")
    public Response<Boolean> delete(@RequestParam("fileNo") String fileNo) {
        try {
            productFileService.delete(fileNo);
            return buildSuccess();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    private <T> Response<T> buildSuccess() {
        return Response.<T>builder()
                .code(ResponseCode.SUCCESS.getCode())
                .info(ResponseCode.SUCCESS.getInfo())
                .build();
    }

    private <T> Response<T> buildErrorResponse(Exception e) {
        if (e instanceof AppException appException) {
            return Response.<T>builder()
                    .code(appException.getCode())
                    .info(appException.getInfo())
                    .build();
        }
        log.error("文件上传未知异常", e);
        return Response.<T>builder()
                .code(ResponseCode.UN_ERROR.getCode())
                .info(ResponseCode.UN_ERROR.getInfo())
                .build();
    }

}
