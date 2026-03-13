package com.lj.iot.biz.service.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.IdUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lj.iot.biz.db.smart.entity.UserClock;
import com.lj.iot.biz.db.smart.entity.UserDevice;
import com.lj.iot.biz.db.smart.service.IUserClockService;
import com.lj.iot.biz.db.smart.service.IUserDeviceService;
import com.lj.iot.biz.hotel.dto.MqttParamDto;
import com.lj.iot.biz.service.BizClockService;
import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.common.util.ValidUtils;
import com.lj.iot.fegin.job.JobFeignClient;
import com.lj.iot.fegin.job.dto.IdStrDto;
import com.lj.iot.fegin.job.dto.ScheduleParamDto;
import com.lj.iot.feign.device.DeviceApiFeignClient;
import com.lj.iot.feign.device.enums.ServiceMethodEnum;
import com.lj.iot.feign.device.form.CallServiceRequest;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

@Service
public class BizClockServiceImpl implements BizClockService {

    @Resource
    private IUserDeviceService userDeviceService;

    @Resource
    private IUserClockService userClockService;

    @Resource
    private JobFeignClient jobFeignClient;
    @Resource
    private DeviceApiFeignClient deviceApiFeignClient;

    @Override
    public void trigger(UserClock clock) {
        UserDevice master = userDeviceService.masterStatus(clock.getMasterDeviceId());
        deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.TRIGGER_CLOCK)
                .appId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).deviceId(master.getDeviceId())
                .params(JSON.toJSON(MqttParamDto.builder()
                        .id(IdUtil.simpleUUID())
                        .time(DateUtil.current())
                        .data(null)
                        .build())).productId(master.getProductId()).build());
    }

    @Override
    public void deleteByDeviceId(String deviceId) {
        userClockService.remove(new QueryWrapper<>(UserClock.builder()
                .masterDeviceId(deviceId)
                .build()));
        jobFeignClient.deleteClockByDeviceId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode(), IdStrDto.builder().id(deviceId).build());
    }

    @Override
    public void deleteByDeviceIdAndCron(String deviceId, String cron, String remark) {
        List<UserClock> userClockList = userClockService.listByMasterDeviceIdAndCronOrRemark(deviceId, cron, remark);
        ValidUtils.listIsEmptyThrow(userClockList, "没有找到该闹钟或者提醒");
        delete(userClockList);
    }

    @Override
    public List<UserClock> listByMasterDeviceId(String masterDeviceId) {
        return userClockService.list(new QueryWrapper<>(UserClock.builder()
                .masterDeviceId(masterDeviceId)
                .build()));
    }

    @Override
    public void delete(UserClock userClock) {
        userClockService.removeById(userClock.getId());
        jobFeignClient.deleteClockByScheduleId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode(), ScheduleParamDto.builder()
                .scheduleId(userClock.getId())
                .deviceId(userClock.getMasterDeviceId())
                .build());
    }

    @Override
    public void delete(List<UserClock> userClockList) {
        for (UserClock userClock : userClockList) {
            delete(userClock);
        }
    }
}