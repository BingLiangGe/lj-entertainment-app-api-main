package com.lj.iot.biz.hotel.dto;

import com.lj.iot.common.base.dto.PageDto;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;

/**
 * 分页
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeviceIdPageDto extends PageDto {

    /**
     * ID
     */
    @NotBlank(message = "ID不能为空")
    private String deviceId;
}
