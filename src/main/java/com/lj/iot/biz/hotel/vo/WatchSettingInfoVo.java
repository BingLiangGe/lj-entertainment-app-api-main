package com.lj.iot.biz.hotel.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WatchSettingInfoVo implements Serializable {
    private static final long serialVersionUID = 1L;

    private String timeValue;

    private String highData;

    private String lowData;


}
