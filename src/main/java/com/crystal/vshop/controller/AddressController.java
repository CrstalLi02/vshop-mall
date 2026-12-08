package com.crystal.vshop.controller;

import com.crystal.vshop.dto.AddressResponseDTO;
import com.crystal.vshop.dto.AddressSaveRequestDTO;
import com.crystal.vshop.common.response.PageResult;
import com.crystal.vshop.common.response.Response;
import com.crystal.vshop.service.auth.IAuthService;
import com.crystal.vshop.model.trade.AddressEntity;
import com.crystal.vshop.service.trade.IAddressService;
import com.crystal.vshop.common.AuthContext;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 收货地址接口（实物发货）：增删改查 + 默认地址管理
 * <p>
 * 归属校验在业务服务收口（防越权）；下单（EXPRESS 商品）传 addressNo，
 * 订单快照收件人/电话/地址。
 */
@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/trade/address")
public class AddressController {

    @Resource
    private IAddressService addressService;

    @Resource
    private IAuthService authService;

    /**
     * 保存地址（addressNo 空新增 / 非空更新；首地址自动默认；上限 20）
     * <p>
     * 邮箱校验规则（controller 层轻量编排，调 auth 域验码）：
     * email 首次填写或与已存邮箱不同 → 必须携带 emailCode 且校验通过（一次性消费）；
     * email 留空 → 按未填写处理；编辑时邮箱未变 → 免重复验证。
     * 调试：POST /api/v1/trade/address/save
     */
    @PostMapping("/save")
    public Response<AddressResponseDTO> save(@RequestBody AddressSaveRequestDTO requestDTO) {
        try {
            String userId = AuthContext.getUserId();
            String email = StringUtils.trimToNull(requestDTO.getEmail());

            // 邮箱变更校验：新增带邮箱 / 编辑改邮箱 → 验证码必验
            if (email != null) {
                boolean needVerify = true;
                if (requestDTO.getAddressNo() != null && !requestDTO.getAddressNo().isBlank()) {
                    AddressEntity exists = addressService.queryByAddressNoAndUser(requestDTO.getAddressNo(), userId);
                    if (exists == null) {
                        throw new AppException(ResponseCode.ADDRESS_NOT_EXIST.getCode(), ResponseCode.ADDRESS_NOT_EXIST.getInfo());
                    }
                    needVerify = !email.equalsIgnoreCase(exists.getEmail());
                }
                if (needVerify) {
                    authService.verifyEmailCode(email, requestDTO.getEmailCode());
                }
            }

            AddressEntity saved = addressService.save(userId, AddressEntity.builder()
                    .addressNo(requestDTO.getAddressNo())
                    .receiver(requestDTO.getReceiver())
                    .phone(requestDTO.getPhone())
                    .province(requestDTO.getProvince())
                    .city(requestDTO.getCity())
                    .region(requestDTO.getRegion())
                    .detailAddress(requestDTO.getDetailAddress())
                    .email(email)
                    .isDefault(requestDTO.getIsDefault())
                    .build());
            return buildSuccess(toResponse(saved));
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 删除地址（归属校验）
     * 调试：POST /api/v1/trade/address/delete?addressNo=ADRxxxx
     */
    @PostMapping("/delete")
    public Response<Boolean> delete(@RequestParam("addressNo") String addressNo) {
        try {
            addressService.delete(AuthContext.getUserId(), addressNo);
            return buildSuccess(true);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 设为默认地址
     * 调试：POST /api/v1/trade/address/set-default?addressNo=ADRxxxx
     */
    @PostMapping("/set-default")
    public Response<Boolean> setDefault(@RequestParam("addressNo") String addressNo) {
        try {
            addressService.markDefault(AuthContext.getUserId(), addressNo);
            return buildSuccess(true);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 我的地址列表（默认地址优先）
     * 调试：GET /api/v1/trade/address/list
     */
    @GetMapping("/list")
    public Response<List<AddressResponseDTO>> list() {
        try {
            List<AddressResponseDTO> list = addressService.queryByUserId(AuthContext.getUserId())
                    .stream().map(this::toResponse).toList();
            return buildSuccess(list);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 管理端：收货地址分页查询（只读运营查看，不含增删改）。
     * <p>
     * 三种用法：
     * ① 全量分页：不传 keyword/userId（地址管理面板默认视图，默认地址在前）；
     * ② 模糊搜索：keyword 匹配用户ID/收件人/电话/邮箱；
     * ③ 买家精确查询：userId 精确过滤（订单管理点击买家弹窗直达）。
     * 走 ADMIN_ONLY_PATHS 由 AdminTokenInterceptor 鉴权。
     * 调试：GET /api/v1/trade/address/admin-list?page=1&size=20&keyword=&userId=
     */
    @GetMapping("/admin-list")
    public Response<PageResult<AddressResponseDTO>> adminList(@RequestParam(value = "page", defaultValue = "1") int page,
                                                              @RequestParam(value = "size", defaultValue = "20") int size,
                                                              @RequestParam(value = "keyword", required = false) String keyword,
                                                              @RequestParam(value = "userId", required = false) String userId) {
        try {
            List<AddressResponseDTO> list = addressService.queryPageAll(page, size, keyword, userId)
                    .stream().map(this::toResponse).toList();
            PageResult<AddressResponseDTO> pageResult = PageResult.<AddressResponseDTO>builder()
                    .list(list)
                    .total(addressService.countPageAll(keyword, userId))
                    .page(Math.max(page, 1))
                    .size(size)
                    .build();
            return buildSuccess(pageResult);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    private AddressResponseDTO toResponse(AddressEntity address) {
        return AddressResponseDTO.builder()
                .addressNo(address.getAddressNo())
                .userId(address.getUserId())
                .receiver(address.getReceiver())
                .phone(address.getPhone())
                .province(address.getProvince())
                .city(address.getCity())
                .region(address.getRegion())
                .detailAddress(address.getDetailAddress())
                .email(address.getEmail())
                .isDefault(address.getIsDefault())
                .createTime(address.getCreateTime())
                .build();
    }

    private <T> Response<T> buildSuccess(T data) {
        return Response.<T>builder()
                .code(ResponseCode.SUCCESS.getCode())
                .info(ResponseCode.SUCCESS.getInfo())
                .data(data)
                .build();
    }

    private <T> Response<T> buildErrorResponse(Exception e) {
        if (e instanceof AppException appException) {
            return Response.<T>builder()
                    .code(appException.getCode())
                    .info(appException.getInfo())
                    .build();
        }
        log.error("收货地址接口未知异常", e);
        return Response.<T>builder()
                .code(ResponseCode.UN_ERROR.getCode())
                .info(ResponseCode.UN_ERROR.getInfo())
                .build();
    }

}
