package com.lj.iot.biz.hotel.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class WatchMsgDto {

    /**
     * 设备 ID
     */
    private String deviceId;

    /**
     * 数据
     */
    private String data;
}
