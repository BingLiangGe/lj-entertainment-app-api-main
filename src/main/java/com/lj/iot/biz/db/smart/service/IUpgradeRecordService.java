package com.lj.iot.biz.db.smart.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lj.iot.biz.db.smart.entity.UpgradeRecord;

/**
 * ota 升级记录
 * @author tyj
 */
public interface IUpgradeRecordService extends IService<UpgradeRecord> {


     UpgradeRecord findUpgradeRecordByNotSuccess(String deviceId, String softWareVersion, String hardwareversion);

}
