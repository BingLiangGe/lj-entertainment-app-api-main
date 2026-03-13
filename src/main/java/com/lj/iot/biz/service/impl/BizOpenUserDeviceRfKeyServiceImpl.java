package com.lj.iot.biz.service.impl;

import com.lj.iot.biz.db.smart.entity.UserDevice;
import com.lj.iot.biz.db.smart.entity.UserDeviceRfKey;
import com.lj.iot.biz.db.smart.service.IUserDeviceRfKeyService;
import com.lj.iot.biz.db.smart.service.IUserDeviceService;
import com.lj.iot.biz.service.BizUserDeviceRfKeyService;
import com.lj.iot.common.util.ValidUtils;
import lombok.extern.slf4j.Slf4j;
import javax.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 用户设备按键
 *
 * @author mz
 * @Date 2023/2/6
 * @since 1.0.0
 */
@Slf4j
@Service
public class BizOpenUserDeviceRfKeyServiceImpl implements BizUserDeviceRfKeyService {
    @Resource
    IUserDeviceRfKeyService userDeviceRfKeyService;

    @Resource
    IUserDeviceService userDeviceService;

    @Override
    public List<UserDeviceRfKey> OfflineList(String masterDeviceId, String deviceId) {
        UserDevice masterDevice = userDeviceService.findDeviceByDeviceIdAndRoomId(masterDeviceId);
        ValidUtils.isNullThrow(masterDevice, "设备数据不存在");
        return userDeviceRfKeyService.listByCondition(masterDevice.getHomeId(),deviceId);
    }
}
