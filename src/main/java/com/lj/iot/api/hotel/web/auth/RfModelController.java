package com.lj.iot.api.hotel.web.auth;

import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.feign.device.RfModelApiFeignClient;
import com.lj.iot.feign.device.dto.IrModelDto;
import com.lj.iot.feign.device.dto.RfModelDto;
import io.swagger.annotations.Api;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 射频型号
 *
 * @author xm
 * @since 2022-07-23
 */
@RestController
@RequestMapping("/api/auth/rf_model")
@Api(tags = "射频型号相关接口")
public class RfModelController {
    @Resource
    private RfModelApiFeignClient rfModelApiFeignClient;

    /**
     * 查询红外设备型号列表
     *
     * @param dto
     * @return
     */
    @GetMapping("list")
    public CommonResultVo<List<RfModelDto>> list(@Valid IrModelDto dto) {
        return rfModelApiFeignClient.rfModelList(RfModelDto.builder()
                .appId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode())
                .deviceTypeId(dto.getDeviceTypeId())
                .brandId(dto.getBrandId())
                .build());
    }
}