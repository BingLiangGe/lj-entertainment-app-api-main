package com.lj.iot.api.hotel.web.auth;

import com.lj.iot.biz.hotel.dto.MqttDeviceDto;
import com.lj.iot.biz.service.BizProductThingModelKeyService;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.feign.device.dto.ProductThingModelKeyDto;
import io.swagger.annotations.Api;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 按键数据
 *
 * @author xm
 * @since 2022-07-23
 */
@RestController
@RequestMapping("/api/auth/product_thing_model_key")
@Api(tags = "产品按键数据相关接口")
public class ProductThingModelKeyController {
    @Resource
    BizProductThingModelKeyService bizProductThingModelKeyService;

    /**
     * 产品按键数据
     *
     * @param dto
     * @return
     */
    @GetMapping("list")
    public CommonResultVo<List<ProductThingModelKeyDto>> list(@Valid MqttDeviceDto dto) {
        return CommonResultVo.SUCCESS(bizProductThingModelKeyService.keyList(dto));
    }
}