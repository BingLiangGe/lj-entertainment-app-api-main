package com.lj.iot.biz.db.smart.service.impl;


import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lj.iot.biz.db.smart.entity.UpgradeRecord;
import com.lj.iot.biz.db.smart.mapper.UpgradeRecordMapper;
import com.lj.iot.biz.db.smart.service.IUpgradeRecordService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * <p>
 * oat升级 服务实现类
 * </p>
 *
 * @author tyj
 */

@Service
public class UpgradeRecordServiceImpl extends ServiceImpl<UpgradeRecordMapper, UpgradeRecord> implements IUpgradeRecordService {

    @Resource
    private UpgradeRecordMapper mapper;

    @Override
    public UpgradeRecord findUpgradeRecordByNotSuccess(String deviceId, String softWareVersion,String hardwareversion) {
        return mapper.findUpgradeRecordByNotSuccess(deviceId,softWareVersion,hardwareversion);
    }
}
