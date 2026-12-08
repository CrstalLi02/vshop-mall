package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 物流轨迹响应 DTO
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ExpressTrackResponseDTO {

    /** 轨迹发生时间 */
    private Date acceptTime;

    /** 轨迹描述 */
    private String acceptStation;

    /** 轨迹状态码 */
    private String state;

}
