package com.lj.iot.biz.hotel.dto;

import com.lj.iot.common.base.dto.PageDto;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 分页
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HomeRoomPageDto extends PageDto {

    /**
     * 房屋ID
     */
    private Long homeId;

    /**
     * 用户ID
     */
    private String userId;
}
