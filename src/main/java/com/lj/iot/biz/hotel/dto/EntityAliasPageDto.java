package com.lj.iot.biz.hotel.dto;

import com.lj.iot.common.base.dto.PageDto;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EntityAliasPageDto extends PageDto {

    private String attrType;

    private String deviceType;
}
