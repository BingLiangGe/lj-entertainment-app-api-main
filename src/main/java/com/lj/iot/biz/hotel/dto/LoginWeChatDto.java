package com.lj.iot.biz.hotel.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginWeChatDto {


    private String account;


    private String code;

    /**
     * 验证码
     */
    private String openId;
}
