package com.lj.iot.api.hotel.web.auth;

import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.feign.device.IrBrandTypeApiFeignClient;
import com.lj.iot.feign.device.dto.IrBrandTypeDto;
import io.swagger.annotations.Api;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 红外产品类型
 *
 * @author xm
 * @since 2022-07-23
 */
@RestController
@RequestMapping("api/auth/ir_brand_type")
@Api(tags = "红外产品类型相关接口")
public class IrBrandTypeController {

    @Resource
    private IrBrandTypeApiFeignClient irBrandTypeApiFeignClient;

    /**
     * 查询红外设备品牌列表
     *
     * @param dto
     * @return
     */
    @GetMapping("list")
    public CommonResultVo<List<IrBrandTypeDto>> list(@Valid IrBrandTypeDto dto) {
        return irBrandTypeApiFeignClient.irBrandTypeList(dto.getDeviceTypeId(), AppPlatEnum.ENTERTAINMENT_APP_ID.getCode());
    }
}