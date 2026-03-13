package com.lj.iot.api.hotel.web.feign;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lj.iot.biz.db.smart.entity.UserDevice;
import com.lj.iot.biz.db.smart.service.IUserDeviceService;
import com.lj.iot.biz.service.BizAppKafkaService;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.common.base.vo.PlatDeviceVo;
import com.lj.iot.feign.device.DeviceApiFeignClient;
import com.lj.iot.feign.device.dto.UpdatePlateDeviceStatusDto;
import com.lj.iot.feign.hotel.HotelKafkaFeignClient;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 酒店kafka 实现
 */
@Slf4j
@RestController
public class InnerHotelKafkaController implements HotelKafkaFeignClient {
    @Resource
    private IUserDeviceService userDeviceService;

    @Resource
    private BizAppKafkaService bizAppKafkaService;

    @Resource
    private DeviceApiFeignClient deviceApiFeignClient;

    @Override
    public CommonResultVo<String> eventTopologyDelete(PlatDeviceVo platDeviceVo) {
        bizAppKafkaService.eventTopologyDelete(platDeviceVo);
        return CommonResultVo.SUCCESS();
    }

    public CommonResultVo<String> eventSubDeviceLine(PlatDeviceVo platDeviceVo) {
        userDeviceService.update(UserDevice.builder().status(true).statusTime(LocalDateTime.now()).build(), new QueryWrapper<>(UserDevice.builder().masterDeviceId(platDeviceVo.getMasterDeviceId()).build()));
        List<UserDevice> userDevices = userDeviceService.list(new LambdaQueryWrapper<UserDevice>().eq(UserDevice::getMasterDeviceId, platDeviceVo.getMasterDeviceId()));
        if (CollectionUtils.isNotEmpty(userDevices)) {
            List<String> deviceIds = userDevices.stream().map(UserDevice::getDeviceId).collect(Collectors.toList());
            deviceApiFeignClient.updatePlateDeviceStatus(UpdatePlateDeviceStatusDto.builder().deviceIds(deviceIds).status(1).statusTime(LocalDateTime.now()).build());
        }
        return CommonResultVo.SUCCESS();
    }

    /**
     * 设备OTA回复
     *
     * @param platDeviceVo
     * @return
     */
    @Override
    public CommonResultVo<String> serviceTopologyOtaReply(PlatDeviceVo platDeviceVo) {
        bizAppKafkaService.serviceTopologyOtaReply(platDeviceVo);
        return CommonResultVo.SUCCESS();
    }

    /**
     * 扫描设备回复
     *
     * @param platDeviceVo
     * @return
     */
    @Override
    public CommonResultVo<String> serviceTopologyDeviceHash(PlatDeviceVo platDeviceVo) {
        bizAppKafkaService.serviceTopologyDeviceHash(platDeviceVo);
        return CommonResultVo.SUCCESS();
    }

    /**
     * 新增设备回复
     *
     * @param platDeviceVo
     * @return
     */
    @Override
    public CommonResultVo<String> serviceTopologyAddReply(PlatDeviceVo platDeviceVo) {
        bizAppKafkaService.serviceTopologyAddReply(platDeviceVo);
        return CommonResultVo.SUCCESS();
    }

    /**
     * 射频学码回复1
     *
     * @param platDeviceVo
     * @return
     */
    @Override
    public CommonResultVo<String> serviceSignalStudyReply(PlatDeviceVo platDeviceVo) {
        bizAppKafkaService.serviceSignalStudyReply(platDeviceVo);
        return CommonResultVo.SUCCESS();
    }

    /**
     * 下发控制回复
     *
     * @param platDeviceVo
     * @return
     */
    @Override
    public CommonResultVo<String> servicePropertiesSetReply(PlatDeviceVo platDeviceVo) {
        bizAppKafkaService.servicePropertiesSetReply(platDeviceVo);
        return CommonResultVo.SUCCESS();
    }

    /**
     * 配网状态蓝牙设备列表
     *
     * @param platDeviceVo
     * @return
     */
    @Override
    public CommonResultVo<String> serviceMeshUnBindReply(PlatDeviceVo platDeviceVo) {
        bizAppKafkaService.serviceMeshUnBindReply(platDeviceVo);
        return CommonResultVo.SUCCESS();
    }

    /**
     * token回复
     *
     * @param platDeviceVo
     * @return
     */
    @Override
    public CommonResultVo<String> serviceLoginTokenReply(PlatDeviceVo platDeviceVo) {
        bizAppKafkaService.serviceLoginTokenReply(platDeviceVo);
        return CommonResultVo.SUCCESS();
    }

    /**
     * 主控锁上报
     *
     * @param platDeviceVo
     * @return
     */
    @Override
    public CommonResultVo<String> serviceLock(PlatDeviceVo platDeviceVo) {
        bizAppKafkaService.serviceLock(platDeviceVo);
        return CommonResultVo.SUCCESS();
    }

    /**
     * 主控绑定设备回复
     *
     * @param platDeviceVo
     * @return
     */
    @Override
    public CommonResultVo<String> serviceDeviceBindReply(PlatDeviceVo platDeviceVo) {
        bizAppKafkaService.serviceDeviceBindReply(platDeviceVo);
        return CommonResultVo.SUCCESS();
    }

    /**
     * 主控上报闹钟消息
     *
     * @param platDeviceVo
     * @return
     */
    @Override
    public CommonResultVo<String> serviceClockReply(PlatDeviceVo platDeviceVo) {
        bizAppKafkaService.serviceClockReply(platDeviceVo);
        return CommonResultVo.SUCCESS();
    }

    /**
     * 离线执行场景上报
     *
     * @param platDeviceVo
     * @return
     */
    @Override
    public CommonResultVo<String> eventTriggerSuccess(PlatDeviceVo platDeviceVo) {
        bizAppKafkaService.eventTriggerSuccess(platDeviceVo);
        return CommonResultVo.SUCCESS();
    }

    /**
     * 主控设备离线
     *
     * @param platDeviceVo
     * @return
     */
    @Override
    public CommonResultVo<String> eventSYSDisConnected(PlatDeviceVo platDeviceVo) {
        bizAppKafkaService.eventSYSDisConnected(platDeviceVo);
        return CommonResultVo.SUCCESS();
    }

    /**
     * 主控设备上线
     *
     * @param platDeviceVo
     * @return
     */
    @Override
    public CommonResultVo<String> eventSYSConnected(PlatDeviceVo platDeviceVo) {
        bizAppKafkaService.eventSYSConnected(platDeviceVo);
        return CommonResultVo.SUCCESS();
    }

    /**
     * 硬件获取场景
     *
     * @param platDeviceVo
     * @return
     */
    @Override
    public CommonResultVo<String> eventSubDeviceTrigger(PlatDeviceVo platDeviceVo) {
        bizAppKafkaService.eventSubDeviceTrigger(platDeviceVo);
        return CommonResultVo.SUCCESS();
    }

    /**
     * `设备离线红外码`
     *
     * @param platDeviceVo
     * @return
     */
    @Override
    public CommonResultVo<String> eventSubDeviceOfflineCode(PlatDeviceVo platDeviceVo) {
        bizAppKafkaService.eventSubDeviceOfflineCode(platDeviceVo);
        return CommonResultVo.SUCCESS();
    }

    /**
     * 查询子设备疏忽据
     *
     * @param platDeviceVo ``1     * @return
     */
    @Override
    public CommonResultVo<String> eventSubDeviceList(PlatDeviceVo platDeviceVo) {
        bizAppKafkaService.eventSubDeviceList(platDeviceVo);
        return CommonResultVo.SUCCESS();
    }

    /**
     * 硬件绑定后上报版本信息
     *
     * @param platDeviceVo
     * @return
     */
    @Override
    public CommonResultVo<String> eventSubDeviceBindSuccess(PlatDeviceVo platDeviceVo) {
        bizAppKafkaService.eventSubDeviceBindSuccess(platDeviceVo);
        return CommonResultVo.SUCCESS();
    }

    /**
     * 硬件上报sos紧急呼叫
     *
     * @param platDeviceVo
     * @return
     */
    @Override
    public CommonResultVo<String> eventSosTopic(PlatDeviceVo platDeviceVo) {
        bizAppKafkaService.eventSosTopic(platDeviceVo);
        return CommonResultVo.SUCCESS();
    }

    @Override
    public CommonResultVo<String> eventDeviceHashTopic(PlatDeviceVo platDeviceVo) {
        bizAppKafkaService.eventDeviceHashTopic(platDeviceVo);
        return CommonResultVo.SUCCESS();
    }

    @Override
    public CommonResultVo<String> eventPropertiesTopic(PlatDeviceVo platDeviceVo) {
        bizAppKafkaService.eventPropertiesTopic(platDeviceVo);
        return CommonResultVo.SUCCESS();
    }
}
