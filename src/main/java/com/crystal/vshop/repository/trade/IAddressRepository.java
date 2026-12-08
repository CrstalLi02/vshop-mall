package com.crystal.vshop.repository.trade;

import com.crystal.vshop.model.trade.AddressEntity;

import java.util.List;

/**
 * 收货地址repository（domain 定义，infrastructure 实现——同 repository 适配 dao）
 */
public interface IAddressRepository {

    /** 保存地址（新增或按归属更新）；isDefault=1 时清同用户其他默认 */
    AddressEntity save(AddressEntity address);

    /** 按地址编号 + 归属查询；不存在/不属于该用户返回 null */
    AddressEntity queryByAddressNoAndUser(String addressNo, String userId);

    /** 查询用户地址列表（默认地址优先，创建时间倒序） */
    List<AddressEntity> queryByUserId(String userId);

    /** 管理端全量地址分页（keyword 模糊匹配用户ID/收件人/电话/邮箱，可空；userId 精确过滤，可空） */
    List<AddressEntity> queryPageAll(int page, int size, String keyword, String userId);

    /** 管理端全量地址总数（过滤口径与 queryPageAll 一致） */
    long countPageAll(String keyword, String userId);

    /** 统计用户地址数量（防滥用上限校验） */
    int countByUserId(String userId);

    /** 删除地址（归属校验后物理删除） */
    int delete(String addressNo, String userId);

    /** 设为默认地址（先清同用户其他默认） */
    void markDefault(String addressNo, String userId);

}
