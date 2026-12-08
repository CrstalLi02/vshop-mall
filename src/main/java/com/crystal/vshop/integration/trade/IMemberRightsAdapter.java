package com.crystal.vshop.integration.trade;

/**
 * 会员权益开通适配层端口（domain 定义，infrastructure 实现）
 * <p>
 * 跨模型操作（如延长登录域用户会员时长）收口在本 Port，
 * 未来对接 member 域时仅替换外部集成实现，业务与策略零改动。
 */
public interface IMemberRightsAdapter {

    /**
     * 为用户开通权益
     *
     * @return 权益凭证描述（写入发货记录，供用户查询追溯）
     */
    String grantRights(String userId, Long orderId, int days);

}
