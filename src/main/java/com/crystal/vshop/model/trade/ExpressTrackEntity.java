package com.crystal.vshop.model.trade;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 物流轨迹节点对象（快递轨迹查询出参）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ExpressTrackEntity {

    /** 轨迹发生时间 */
    private Date acceptTime;

    /** 轨迹描述（揽收/运输中/派送中/已签收等） */
    private String acceptStation;

    /** 轨迹状态码（渠道原文，快递鸟 State：0-无轨迹 2-运输中 3-签收 等） */
    private String state;

}
