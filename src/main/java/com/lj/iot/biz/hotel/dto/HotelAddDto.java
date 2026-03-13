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
public class HotelAddDto {

    /**
     * 酒店名
     */
    @NotBlank(message = "酒店名不能为空")
    private String hotelName;
}
