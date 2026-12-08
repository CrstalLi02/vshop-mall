package com.crystal.vshop.service.trade;

import com.crystal.vshop.model.trade.AddressEntity;

import java.util.List;

/**
 * 收货地址业务服务接口（实物发货）
 * <p>
 * 职责：地址新增/更新/删除、默认地址互斥管理、归属校验（防越权）；
 * 下单快照收货地址由订单域经repository查询组装（本服务不做跨域编排）。
 */
public interface IAddressService {

    /**
     * 保存地址：addressNo 为空新增（ADR 号段发号）；非空按归属更新。
     * 防滥用：每用户地址数量上限（可配置，默认 20）；
     * 默认地址互斥：isDefault=1 时清同用户其他默认；首地址自动设默认。
     */
    AddressEntity save(String userId, AddressEntity address);

    /**
     * 删除地址（归属校验，防越权删除他人地址）
     */
    void delete(String userId, String addressNo);

    /**
     * 设为默认地址（归属校验 + 清其他默认）
     */
    void markDefault(String userId, String addressNo);

    /**
     * 用户地址列表（默认地址优先）
     */
    List<AddressEntity> queryByUserId(String userId);

    /**
     * 管理端全量地址分页（keyword 模糊匹配用户ID/收件人/电话/邮箱，可空；userId 精确过滤，可空）
     */
    List<AddressEntity> queryPageAll(int page, int size, String keyword, String userId);

    /**
     * 管理端全量地址总数（过滤口径与 queryPageAll 一致）
     */
    long countPageAll(String keyword, String userId);

    /**
     * 按地址编号 + 归属查询；不存在/不属于该用户返回 null（下单快照用）
     */
    AddressEntity queryByAddressNoAndUser(String addressNo, String userId);

}
