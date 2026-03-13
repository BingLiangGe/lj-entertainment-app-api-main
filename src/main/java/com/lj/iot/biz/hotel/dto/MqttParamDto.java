package com.lj.iot.biz.hotel.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MqttParamDto {

    /**
     * 消息ID
     */
    private String id;

    /**
     * 时间戳
     */
    private Long time;

    /**
     * 参数
     */
    private Object data;
}
