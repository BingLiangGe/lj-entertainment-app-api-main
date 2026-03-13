package com.lj.iot.biz.hotel.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubLoginDto {

    /**
     * 账号
     */
    @NotBlank(message = "账号不能为空")
    private String deviceId;
}
