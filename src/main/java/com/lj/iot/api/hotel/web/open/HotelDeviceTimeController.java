package com.lj.iot.api.hotel.web.open;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lj.iot.biz.db.smart.entity.HotelDeviceTime;
import com.lj.iot.biz.db.smart.entity.UserDevice;
import com.lj.iot.biz.db.smart.service.IHotelDeviceTimeService;
import com.lj.iot.biz.db.smart.service.IUserDeviceService;
import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.feign.device.DeviceApiFeignClient;
import com.lj.iot.feign.device.enums.ServiceMethodEnum;
import com.lj.iot.feign.device.form.CallServiceRequest;
import io.swagger.annotations.Api;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * <p>
 * 设备续费时间 前端控制器
 * </p>
 *
 * @author xm
 * @since 2023-04-08
 */
@RequestMapping("api/open")
@RestController
@Api(tags = "设备续费时间相关接口")
public class HotelDeviceTimeController {
    @Resource
    private IHotelDeviceTimeService hotelDeviceTimeService;

    @Resource
    private IUserDeviceService userDeviceService;

    @Resource
    private DeviceApiFeignClient deviceApiFeignClient;

    /**
     * 新增酒店时间
     *
     * @return
     */
    @PostMapping("/set_device_time")
    public CommonResultVo<Boolean> setDeviceTime(@RequestBody @Valid HotelDeviceTime hotelDeviceTime) {
        hotelDeviceTimeService.saveOrUpdate(hotelDeviceTime);
        UserDevice userDevice = userDeviceService.getOne(new QueryWrapper<>(UserDevice.builder().deviceId(hotelDeviceTime.getId()).build()));
        Duration duration = Duration.between(LocalDateTime.now(), hotelDeviceTime.getDatetime());
        hotelDeviceTime.setLongDatetime(duration.toSeconds());

        deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.OTA_UPGRADE).appId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).deviceId(hotelDeviceTime.getId()).params(JSON.toJSON(hotelDeviceTime)).productId(userDevice.getProductId()).build());
        return CommonResultVo.SUCCESS();
    }

    /**
     * 新增酒店时间
     *
     * @return
     */
    @GetMapping("/find_device_time")
    public CommonResultVo<HotelDeviceTime> findDeviceTime(HotelDeviceTime hotelDeviceTime) {
        HotelDeviceTime one = hotelDeviceTimeService.getById(hotelDeviceTime.getId());
        if (one == null) {
            return CommonResultVo.SUCCESS(one);
        }
        Duration duration = Duration.between(LocalDateTime.now(), one.getDatetime());
        one.setLongDatetime(duration.toSeconds());
        return CommonResultVo.SUCCESS(one);
    }
}