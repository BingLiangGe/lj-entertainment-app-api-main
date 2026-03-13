package com.lj.iot.biz.service.aiui;

import com.lj.iot.biz.service.aiui.dto.DeviceNotificationDto;

/**
 * 3326通知
 */
public interface IDeviceNotificationService {

    void handle(DeviceNotificationDto deviceNotificationDto);
}
