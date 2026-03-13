package com.lj.iot.biz.service.aiui;

import com.alibaba.fastjson.JSONObject;
import com.lj.iot.biz.db.smart.entity.UserDevice;
import com.lj.iot.biz.db.smart.entity.UserDeviceRfKey;
import com.lj.iot.biz.db.smart.service.IUserDeviceRfKeyService;
import com.lj.iot.biz.db.smart.service.IUserDeviceService;
import com.lj.iot.biz.service.aiui.dto.DeviceNotificationDto;
import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.feign.device.DeviceApiFeignClient;
import com.lj.iot.feign.device.enums.ServiceMethodEnum;
import com.lj.iot.feign.device.form.CallServiceRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;

/**
 * 3326绑定子设备
 */
@Slf4j
@Component("deviceNotifi_rfData")
public class IDeviceNotifRfData implements IDeviceNotificationService {

    @Resource
    private IUserDeviceService userDeviceService;

    @Resource
    private IUserDeviceRfKeyService userDeviceRfKeyService;

    @Resource
    private DeviceApiFeignClient deviceApiFeignClient;

    /**
     * 插槽
     *
     * @param deviceNotificationDto
     */
    @Override
    public void handle(DeviceNotificationDto deviceNotificationDto) {
        log.info("3326主控发送回调edit---->{}", deviceNotificationDto.getMasterDeviceId());
        List<UserDevice> list = userDeviceService.selectUserDeviceWith3326(deviceNotificationDto.getHomeId());

        if (!list.isEmpty()) {
            UserDeviceRfKey userDeviceRfKey = userDeviceRfKeyService.getById(deviceNotificationDto.getMasterDeviceId());
            list.forEach(userDevice -> {
                JSONObject respJson = new JSONObject();
                respJson.put("deviceId", userDeviceRfKey.getDeviceId());
                respJson.put("code", userDeviceRfKey.getCodeData());
                respJson.put("keyCode", userDeviceRfKey.getKeyCode());
                respJson.put("modelId", userDeviceRfKey.getModelId());
                deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.DEVICE_RFDATA).appId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).deviceId(deviceNotificationDto.getMasterDeviceId()).params(respJson).build());
            });
        }
    }
}