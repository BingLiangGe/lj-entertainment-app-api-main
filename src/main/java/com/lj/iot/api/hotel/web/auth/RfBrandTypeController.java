package com.lj.iot.api.hotel.web.auth;

import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.feign.device.RfBrandTypeApiFeignClient;
import com.lj.iot.feign.device.dto.RfBrandTypeDto;
import io.swagger.annotations.Api;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 射频设备品牌
 *
 * @author xm
 * @since 2022-07-23
 */
@RestController
@RequestMapping("api/auth/rf_brand_type")
@Api(tags = "射频设备品牌相关接口")
public class RfBrandTypeController {
    @Resource
    private RfBrandTypeApiFeignClient rfBrandTypeApiFeignClient;

    /**
     * 查询射频设备品牌列表
     *
     * @param dto
     * @return
     */
    @GetMapping("list")
    public CommonResultVo<List<RfBrandTypeDto>> list(@Valid RfBrandTypeDto dto) {
        return rfBrandTypeApiFeignClient.rfBrandTypeInfo(dto.getDeviceTypeId(), AppPlatEnum.ENTERTAINMENT_APP_ID.getCode());
    }
}