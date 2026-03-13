package com.lj.iot.biz.service;

import com.lj.iot.biz.db.smart.entity.UserDeviceRfKey;

import java.util.List;

/**
 * 用户设备按键
 */
public interface BizUserDeviceRfKeyService {

    List<UserDeviceRfKey> OfflineList(String masterDeviceId, String deviceId);
}
