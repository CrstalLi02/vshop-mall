package com.crystal.vshop.controller;

import com.crystal.vshop.dto.ExpressTrackResponseDTO;
import com.crystal.vshop.common.response.Response;
import com.crystal.vshop.model.trade.ExpressTrackEntity;
import com.crystal.vshop.service.trade.IExpressTrackService;
import com.crystal.vshop.common.AuthContext;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 物流轨迹接口（实物发货）：按订单号查询快递轨迹
 * <p>
 * 订单归属校验在业务服务收口（防越权）；轨迹经 IExpressTrackAdapter
 * （mock 模拟 / 快递鸟真实）查询。
 */
@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/trade/logistics")
public class LogisticsController {

    @Resource
    private IExpressTrackService expressTrackService;

    /**
     * 查询订单物流轨迹（EXPRESS 交付订单；虚拟订单返回空列表）
     * 调试：GET /api/v1/trade/logistics/track?orderNo=Txxxx
     */
    @GetMapping("/track")
    public Response<List<ExpressTrackResponseDTO>> track(@RequestParam("orderNo") String orderNo) {
        try {
            List<ExpressTrackResponseDTO> tracks = expressTrackService
                    .queryByOrderNo(AuthContext.getUserId(), orderNo)
                    .stream().map(this::toResponse).toList();
            return Response.<List<ExpressTrackResponseDTO>>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(tracks)
                    .build();
        } catch (AppException appException) {
            return Response.<List<ExpressTrackResponseDTO>>builder()
                    .code(appException.getCode())
                    .info(appException.getInfo())
                    .build();
        } catch (Exception e) {
            log.error("物流轨迹查询未知异常. orderNo={}", orderNo, e);
            return Response.<List<ExpressTrackResponseDTO>>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    private ExpressTrackResponseDTO toResponse(ExpressTrackEntity track) {
        return ExpressTrackResponseDTO.builder()
                .acceptTime(track.getAcceptTime())
                .acceptStation(track.getAcceptStation())
                .state(track.getState())
                .build();
    }

}
