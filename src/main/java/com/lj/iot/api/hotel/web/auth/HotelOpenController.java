package com.lj.iot.api.hotel.web.auth;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lj.iot.biz.db.smart.entity.HotelOpen;
import com.lj.iot.biz.db.smart.entity.UserDevice;
import com.lj.iot.biz.db.smart.service.IHotelOpenService;
import com.lj.iot.biz.db.smart.service.IUserDeviceService;
import com.lj.iot.common.base.dto.UserDto;
import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.common.sso.util.LoginUtils;
import com.lj.iot.feign.device.DeviceApiFeignClient;
import com.lj.iot.feign.device.dto.PlatDeviceDto;
import com.lj.iot.feign.device.enums.ServiceMethodEnum;
import com.lj.iot.feign.device.form.CallServiceRequest;
import io.swagger.annotations.Api;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;

/**
 * <p>
 *  前端控制器
 * </p>
 *
 * @author xm
 * @since 2023-05-16
 */
@Controller
@RequestMapping("api/auth/menu/hotelOpen")
@Api(tags = "打开房门操作相关接口")
public class HotelOpenController {
    @Resource
    IHotelOpenService hotelOpenService;
    @Resource
    IUserDeviceService userDeviceService;

    @Resource
    private DeviceApiFeignClient deviceApiFeignClient;

    /**
     * 操作开房
     * @return
     */
    @PostMapping("option")
    public CommonResultVo<Boolean> option(@RequestBody HotelOpen hotelOpen) {
        hotelOpen.setOptionUser(LoginUtils.getUser().getActualUserId());
        CommonResultVo<Boolean> success = CommonResultVo.SUCCESS(hotelOpenService.updateById(hotelOpen));
        List<UserDevice> list = userDeviceService.list(new QueryWrapper<>(UserDevice.builder()
                .homeId(hotelOpen.getHomeId())
                .signalType("MASTER")
                .build()));
        for (UserDevice userDevice:list) {
            userDeviceService.saveOrUpdate(UserDevice.builder()
                    .deviceId(userDevice.getDeviceId())
                            .isDel(hotelOpen.getOpenStatus() == 1)
                    .build());

            deviceApiFeignClient.editPlatDevice(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode(), PlatDeviceDto.builder()
                    .deviceId(userDevice.getDeviceId()).isDel(hotelOpen.getOpenStatus() == 1).build());

            deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.OTA_UPGRADE)
                    .appId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).deviceId(userDevice.getDeviceId())
                    .params(new HashMap<String,Object>(){{
                        put("id",userDevice.getDeviceId());
                        put("enable",hotelOpen.getOpenStatus());
                    }})
                    .productId(userDevice.getProductId()).build());
        }
        return success;
    }
}