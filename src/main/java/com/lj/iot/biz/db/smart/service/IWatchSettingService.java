package com.lj.iot.biz.db.smart.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lj.iot.biz.hotel.vo.WatchSettingInfoVo;
import com.lj.iot.biz.db.smart.entity.WatchSetting;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author tyj
 * @since 2023-10-25
 */
public interface IWatchSettingService extends IService<WatchSetting> {


    WatchSettingInfoVo getWathSettingByDeviceIdAndType(String deviceId, Integer dataType);
}
